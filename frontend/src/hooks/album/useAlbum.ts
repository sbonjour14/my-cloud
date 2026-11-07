import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { albumKeys } from "./albumKeys";
import { getAlbums } from "@/lib/http-api/album/getAlbums";


export function useAlbum(parentId: string) {
    return useQuery({
        queryFn: () =>getAlbums(parentId),
        queryKey: albumKeys.album(parentId),
        placeholderData: keepPreviousData
    });
}