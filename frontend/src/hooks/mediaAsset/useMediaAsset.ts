import { useQuery } from "@tanstack/react-query";
import { mediaAssetsKeys } from "./mediaAssetsKeys";
import { getMediaAsset } from "@/lib/http-api/media";


export function useMediaAsset(id: string) {
    return useQuery({
        queryFn: () => getMediaAsset(id),
        queryKey: mediaAssetsKeys.detail(id),
    });
}