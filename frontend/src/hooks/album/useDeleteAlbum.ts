import { deleteAlbum } from "@/lib/http-api/album/deleteAlbum";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { albumKeys } from "./albumKeys";
import type { AlbumSummary } from "@/types/album";
import { mediaAssetsKeys } from "../mediaAsset";


export function useDeleteAlbum() {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: (a: AlbumSummary) => deleteAlbum(a.id),
        onSuccess: (_, a) => {
            queryClient.invalidateQueries({ queryKey: albumKeys.album(a.id) });
            queryClient.invalidateQueries({ queryKey: mediaAssetsKeys.album(undefined, a.id) });

            if (a.parentId) {
                queryClient.invalidateQueries({ queryKey: albumKeys.album(a.parentId) });
            }
        }
    });
}
