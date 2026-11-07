import { keepPreviousData, useInfiniteQuery } from "@tanstack/react-query";
import { mediaAssetsKeys } from "./mediaAssetsKeys";
import { getScroll } from "@/lib/http-api/media";
import type { ScrollParams } from "@/types";


export function useInfiniteMediaAssets(p: ScrollParams) {
    const { albumId, type, cursor: initialCursor } = p;

    return useInfiniteQuery({
        queryKey: mediaAssetsKeys.album(type, albumId),
        queryFn: ({ pageParam }) => getScroll({ ...p, cursor: pageParam }),
        initialPageParam: initialCursor,
        getNextPageParam: (lastPage) => lastPage.nextCursor ?? undefined,
        placeholderData: keepPreviousData
    });
}