import { useQueryClient, useMutation } from "@tanstack/react-query";
import { useEffect, useRef, useState, type ReactNode } from "react";
import { getChunkSizeof, getFileType, getNonUploadedRanges } from "@/utils/upload";
import axios from "axios";
import { uploadSessionInit } from "@/lib/http-api/upload/uploadSessionInit";
import type { ByteRange, UploadSessionResponse } from "@/types";
import { getUploadSession } from "@/lib/http-api/upload/getUploadSession";
import { uploadChunk } from "@/lib/http-api/upload/uploadChunks";
import { UploadContext, type UploadSession } from "@/provider/upload";
import { mediaAssetsKeys } from "@/hooks/mediaAsset";


export function UploadProvider({ children }: { children: ReactNode }) {
    const queryClient = useQueryClient();
    const [uploads, setUploads] = useState<UploadSession[]>([]);
    const uploadedSizes = useRef<Map<string, number>>(new Map());
    const files = useRef<Map<string, File>>(new Map());
    const hasActiveUpload = uploads.some(item => item.status === "UPLOADING");

    function invalidateAssets(type: UploadSession["type"], parentId?: string) {
        return Promise.all([
            queryClient.invalidateQueries({ queryKey: mediaAssetsKeys.album(type, parentId) }),
            queryClient.invalidateQueries({ queryKey: mediaAssetsKeys.album(undefined, parentId) }),
            queryClient.invalidateQueries({ queryKey: mediaAssetsKeys.count() }),
        ]);
    }

    function setStatus(id: string, status: UploadSession["status"]) {
        setUploads(prev => prev.map(i => (i.id === id ? { ...i, status } : i)));
    }

    useEffect(() => {
        if (!hasActiveUpload) return;

        const intervalId = setInterval(() => {
            setUploads(prev => prev.map(item => {
                const current = uploadedSizes.current.get(item.id);
                if (current !== undefined && current !== item.uploadedSize && item.status !== "COMPLETE") {
                    return { ...item, uploadedSize: current };
                }
                return item;
            }));
        }, 1000);

        return () => clearInterval(intervalId);
    }, [hasActiveUpload]);

    // true = upload terminé, false = pause / annulation / échec
    async function uploadChunks(
        id: string,
        uploadId: string,
        file: File,
        signal: AbortSignal,
        ranges: ByteRange[]
    ): Promise<boolean> {
        const size = file.size;
        let i = 0;

        const notUploadedRanges = getNonUploadedRanges(ranges, size, getChunkSizeof(file));

        while (!signal.aborted && i < notUploadedRanges.length) {
            const start = notUploadedRanges[i].byteStart;
            const end = notUploadedRanges[i].byteEnd;

            try {
                await uploadChunk(uploadId, file, start, end, signal);

                const newSize: number = uploadedSizes.current.get(id)! + (end - start + 1);
                uploadedSizes.current.set(id, newSize);
                i++;
            } catch {
                if (!signal.aborted) {
                    setStatus(id, "PAUSED");
                    return false;
                }
            }
        }

        if (signal.aborted) {
            return false;
        }

        setUploads(prev => prev.map(item => {
            if (item.id === id) {
                return { ...item, uploadedSize: item.totalSize, status: "COMPLETE" };
            }
            return item;
        }));
        uploadedSizes.current.set(id, size);
        files.current.delete(id); // plus besoin du fichier une fois terminé
        return true;
    }

    async function init(file: File, abortController: AbortController, parentId?: string): Promise<boolean> {
        const newItem: UploadSession = {
            id: crypto.randomUUID(),
            name: file.name,
            status: "LOADING",
            totalSize: file.size,
            uploadedSize: 0,
            abortController: abortController,
            type: getFileType(file),
            parentId: parentId
        };
        // add new upload item to list for ui
        uploadedSizes.current.set(newItem.id, 0);
        // save file now so that resume still works if init fails below
        files.current.set(newItem.id, file);
        setUploads(prev => [...prev, newItem]);

        try {
            const data = await uploadSessionInit(file, parentId);

            if (data.fileAlreadyExists) {
                setUploads(prev => prev.map(item => {
                    if (item.id === newItem.id) {
                        const itemm: UploadSession = { ...newItem, status: "COMPLETE", uploadedSize: file.size };
                        return itemm;
                    }
                    return item;
                }));
                files.current.delete(newItem.id);
                return true;
            }
            const uploadId = data.url.split("/").pop()!;

            const uploadSession: UploadSessionResponse = await getUploadSession(uploadId);

            setUploads(prev => prev.map(item => {
                if (item.id === newItem.id)
                    return { ...item, uploadId: uploadId, status: "UPLOADING", uploadedSize: uploadSession.uploadedSize };
                return item;
            }));
            uploadedSizes.current.set(newItem.id, uploadSession.uploadedSize);

            if (uploadSession.status === "UPLOADING") {
                return await uploadChunks(newItem.id, uploadId, file, abortController.signal, uploadSession.uploadedRanges);
            }
            alert("upload failed, please retry");
            setStatus(newItem.id, "PAUSED");
            return false;
        } catch (error) {
            // quelle que soit l'erreur, l'item ne doit pas rester bloqué sur "LOADING"/"UPLOADING"
            setStatus(newItem.id, "PAUSED");
            if (axios.isAxiosError(error)) {
                alert(error.response?.data.message);
            }
            return false;
        }
    }

    const mutationInit = useMutation({
        mutationFn: ({ file, parentId }: { file: File; parentId?: string }) => {
            return init(file, new AbortController(), parentId);
        },
        onSuccess: (done, { file, parentId }) => {
            if (!done) return;
            return invalidateAssets(getFileType(file), parentId);
        },
    });

    const mutationResume = useMutation({
        mutationFn: async (item: UploadSession): Promise<boolean> => {
            const file: File | undefined = files.current.get(item.id);
            if (!file) {
                alert("can't find the file, please select it and try again");
                item.abortController.abort();
                files.current.delete(item.id);
                return false;
            }
            const ac = new AbortController();
            setUploads(prev => prev.map(i => {
                if (i.id === item.id) {
                    return { ...i, status: "UPLOADING", abortController: ac };
                }
                return i;
            }));

            // nouvelle session (session expirée, ou init qui avait échoué avant d'en créer une)
            const restart = async (): Promise<boolean> => {
                const res = await uploadSessionInit(file, item.parentId);
                if (res.fileAlreadyExists) {
                    uploadedSizes.current.set(item.id, item.totalSize);
                    setUploads(prev => prev.map(i => i.id === item.id ? { ...i, status: "COMPLETE", uploadedSize: item.totalSize } : i));
                    files.current.delete(item.id);
                    return false;
                }
                const newUploadId = res.url.split("/").pop()!;
                uploadedSizes.current.set(item.id, 0);
                setUploads(prev => prev.map(i => i.id === item.id ? { ...i, uploadId: newUploadId, uploadedSize: 0 } : i));
                return await uploadChunks(item.id, newUploadId, file, ac.signal, []);
            };

            if (!item.uploadId) {
                return await restart();
            }

            try {
                const uploadSession = await getUploadSession(item.uploadId);
                uploadedSizes.current.set(item.id, uploadSession.uploadedSize);

                return await uploadChunks(item.id, item.uploadId, file, ac.signal, uploadSession.uploadedRanges);
            } catch (error) {
                if (!(axios.isAxiosError(error) && error.response?.status === 404)) throw error;
                return await restart();
            }
        },
        onSuccess: (done, item) => {
            if (!done) return;
            return invalidateAssets(item.type, item.parentId);
        },
        onError: (_, item) => {
            setStatus(item.id, "PAUSED");
        },
    });


    return (
        <UploadContext.Provider
            value={{
                upload: (file: File, parentId?: string) => {
                    mutationInit.mutate({ file, parentId });
                },
                pause: (item: UploadSession) => {
                    // abort hors du updater (un updater doit rester pur)
                    const current = uploads.find(i => i.id === item.id) ?? item;
                    current.abortController.abort();
                    setStatus(item.id, "PAUSED");
                },
                cancel: (item: UploadSession) => {
                    const current = uploads.find(i => i.id === item.id) ?? item;
                    current.abortController.abort();
                    files.current.delete(item.id);
                    uploadedSizes.current.delete(item.id);
                    setUploads(prev => prev.filter(i => i.id !== item.id));
                },
                resume: (item: UploadSession) => {
                    mutationResume.mutate(item);
                },

                close: (id: UploadSession) => {
                    console.log("close",id);
                },
                uploads: uploads,
            }}
        >
            {children}
        </UploadContext.Provider>
    );
}