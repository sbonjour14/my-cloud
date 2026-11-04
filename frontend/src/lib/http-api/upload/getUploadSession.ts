
import { api } from "@/lib/axios";
import type { UploadSession} from "@/types";
import { uploadsessionsUrl } from ".";


export async function getUploadSession(id: string) : Promise<UploadSession>{
    const res = await api.get(uploadsessionsUrl + "/" + id);
    return res.data;
}