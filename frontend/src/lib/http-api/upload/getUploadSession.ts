
import { api } from "@/lib/axios";
import { uploadsessionsUrl } from ".";
import type { UploadSessionResponse } from "@/types";


export async function getUploadSession(id: string) : Promise<UploadSessionResponse>{
    const res = await api.get(uploadsessionsUrl + "/" + id);
    return res.data;
}