import { api } from "@/lib/axios";
import { uploadsessionsUrl} from ".";

export async function uploadSessionDelete(uploadId: string) : Promise<void> {
    await api.delete(`${uploadsessionsUrl}/${uploadId}`);
}