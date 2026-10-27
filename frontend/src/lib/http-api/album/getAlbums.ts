import { api } from "@/lib/axios";
import { albumUrl, type AlbumSummary } from "@/types/album";


export async function getAlbums(parentId?: string): Promise<AlbumSummary[]> {
  const { data } = await api.get<AlbumSummary[]>(albumUrl, {
    params: { parentId },
  });
  return data;
}