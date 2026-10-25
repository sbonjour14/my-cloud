import { createUrl, type AlbumSummary, type CreateAlbumRequest } from "@/types/album";
import { api } from "../../axios";



export async function createAlbum(request: CreateAlbumRequest) : Promise<AlbumSummary> {
    const {data} = await api.post(createUrl, request);

    return data;
}