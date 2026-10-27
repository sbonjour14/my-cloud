import { albumUrl  } from "@/types/album";
import { api } from "../../axios";



export async function deleteAlbum(id : string) : Promise<void> {
    await api.delete(`${albumUrl}/${id}`);
}