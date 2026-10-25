import { useMutation, useQueryClient } from "@tanstack/react-query";
import { albumKeys } from "./albumKeys";
import { createAlbum } from "@/lib/http-api/album/createAlbum";


export function useCreateAlbum() {
    const queryClient = useQueryClient();

    return useMutation({
        mutationFn: createAlbum,
        onSuccess: (_data, body) => {
            queryClient.invalidateQueries({queryKey: albumKeys.album(body.parentId)})
        }
    })
}