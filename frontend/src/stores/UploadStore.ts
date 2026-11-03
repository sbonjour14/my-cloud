import { mediaAssetsKeys } from "@/hooks/mediaAsset";
import { uploadChunk } from "@/lib/http-api/upload/uploadChunks";
import { uploadSessionDelete } from "@/lib/http-api/upload/uploadSessionDelete";
import { uploadSessionInit } from "@/lib/http-api/upload/uploadSessionInit";
import { queryClient } from "@/lib/queryClient";
import type { ByteRange, UploadSessionStatus } from "@/types";
import { getChunkSizeof, getFileType, getNonUploadedRanges } from "@/utils/upload";
import axios from "axios";
import {create } from "zustand"
    
const files: Map<string, File> = new Map();

type UploadStatus = UploadSessionStatus | "CANCELED" | "LOADING" | "FAILED";

export type UploadSession = {
    id: string;
    name: string;
    status: UploadStatus
    uploadedSize: number;
    totalSize: number;
    abortController: AbortController;
    type: "IMAGE" | "VIDEO";
    parentId ?: string,
    uploadId ?: string, // id from backend 
    assetId ?: string
    error ?: string
}

export type UploadStore = {
    uploads: UploadSession[]
    cancel : (itemId: string) => void
    close: (itemId: string) => void
    pause: (itemId: string) => void
    upload: (file: File, parentId ?:string) => Promise<void>
}

export const useUploadStore = create<UploadStore>()((set, get) => {

    const getItem : (itemId: string) => UploadSession | undefined= (itemId) =>  {
        return get().uploads.find(i => i.id === itemId);
    }

    const addItem = (item: UploadSession, file: File) => {
        set(state => ({ uploads: [...state.uploads, item] }));
        files.set(item.id, file);
    }

    const removeItem = (itemId: string) => {
        set(state => ({ uploads: state.uploads.filter(i => i.id !== itemId) }))
        files.delete(itemId);
    }

    const updateItem = (id: string, changes: Partial<UploadSession>) => {
        set(state => ({
            uploads: state.uploads.map(i => i.id === id ? { ...i, ...changes } : i)
        }))
    }

    function getIdFromUrl(url: string) {
        return url.split('/').pop()!;
    }

    function getErrorMessage(error: unknown): string {
        if (axios.isAxiosError(error)) {
            return error.response?.data?.message ?? error.message;
        }
        if (error instanceof Error) {
            return error.message;
        }
        return "Unexpected error";
    }

    function createUpload(file: File, parentId ?: string) : UploadSession {
        const newUpload: UploadSession = {
            id: crypto.randomUUID(),
            name: file.name,
            status: "LOADING",
            uploadedSize: 0,
            totalSize: file.size,
            abortController: new AbortController(),
            type: getFileType(file),
            parentId
        }
        addItem(newUpload, file);
        return newUpload;
    }

    async function sendChunks(itemId: string, chunks: ByteRange[]) : Promise<boolean>{
        const item = getItem(itemId);
        if (!item || item.status !== "UPLOADING")
            return false;

        const file = files.get(itemId)
        if(!file) {
            updateItem(itemId, {status: "FAILED", error:"File not found"});
            return false;
        }
        const signal = item.abortController.signal;
        const chunkSize = getChunkSizeof(file);
        const ranges = getNonUploadedRanges(chunks, file.size, chunkSize);

        let i = 0;
        let url: string | null = null;
        let uploaded = item.uploadedSize;

        while (!signal.aborted && i < ranges.length) {

            const start = ranges[i].byteStart;
            const end = ranges[i].byteEnd;

            try {
                url = await uploadChunk(item.uploadId!, file, start, end, signal);
            } catch (err) {
                if(signal.aborted) return false;
                updateItem(itemId, { error: getErrorMessage(err), status: "FAILED" })
                return false;
            }

            uploaded += end - start + 1;
            updateItem(itemId, { uploadedSize: uploaded });
            i++
        }
        if(signal.aborted)
            return false;

        if(url == null) {
            updateItem(itemId, { error: "Could not find new media url", status: "COMPLETE" })
            return false;
        }
        updateItem(itemId, { uploadedSize: file.size, status: "COMPLETE", assetId: getIdFromUrl(url) });
        return true;
    }


    async function finaliseUpload(itemId: string) {
        const item = getItem(itemId);
        if (!item) return;
        files.delete(itemId);
        return Promise.all([
            queryClient.invalidateQueries({ queryKey: mediaAssetsKeys.album(item.type, item.parentId) }),
            queryClient.invalidateQueries({ queryKey: mediaAssetsKeys.album(undefined, item.parentId) }),
            queryClient.invalidateQueries({ queryKey: mediaAssetsKeys.count() })
        ]);
    }

    return {
        uploads: [],

        cancel: (itemId) => {
            const item = getItem(itemId);
            if(!item || item.status === "LOADING") return;
            item.abortController.abort();
            removeItem(itemId);
            if(item.uploadId) {
                uploadSessionDelete(item.uploadId).catch(() => {});
            }
        },

        close: (itemId) => {
            const item = getItem(itemId);
            if (!item || item.status !== "COMPLETE") return;
            removeItem(itemId);
        },

        pause: (itemId) =>  {
            const item = getItem(itemId);
            if(!item || (item.status !== "UPLOADING")) return;
            item.abortController.abort();
            updateItem(itemId, {status: "PAUSED"});
        },

        upload: async (file, parentId) => {
            const uploadSession = createUpload(file, parentId);
            let data;
            try {
                data = await uploadSessionInit(file, parentId);
            } catch (err) {
                updateItem(uploadSession.id, { error: getErrorMessage(err), status: "FAILED"})
                return;
            }


            if(data.fileAlreadyExists){
                updateItem(uploadSession.id, {status: "COMPLETE", assetId: getIdFromUrl(data.url), uploadedSize: file.size})
                await finaliseUpload(uploadSession.id);
                return;
            }

            updateItem(uploadSession.id, {uploadId: getIdFromUrl(data.url), status: "UPLOADING"});

            const res: boolean = await sendChunks(uploadSession.id, []);
            if(res)
                await finaliseUpload(uploadSession.id);
        },
    }
});