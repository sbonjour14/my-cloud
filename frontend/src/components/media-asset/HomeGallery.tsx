import { useInfiniteMediaAssets } from "@/hooks/mediaAsset/useInfiniteMediaAssets"
import { type MediaAssetSummaryResponse, type ScrollParams } from "@/types"
import { Spinner } from "../ui/spinner";
import MediaAssetCard from "./media-asset-card";
import { useEffect, useMemo, useRef } from "react";
import { AnimatePresence } from "motion/react";

type GalleryRow =
    | { type: "header"; key: string; label: string }
    | { type: "photo"; key: string; item: MediaAssetSummaryResponse };

const formatter = new Intl.DateTimeFormat("en-US", {
    month: "long",
    year: "numeric",
    timeZone: "UTC",
});

const dateToLabel = (key: string) =>
    formatter.format(new Date(`${key}-01T00:00:00Z`));

const formatData = (data: MediaAssetSummaryResponse[] | undefined): GalleryRow[] => {
    const rows: GalleryRow[] = [];
    let currentDate = "";

    for (const ma of data ?? []) {
        const date = ma.takenAt.substring(0, 7);
        if (date !== currentDate) {
            rows.push({ type: "header", key: date, label: dateToLabel(date) });
            currentDate = date;
        }
        rows.push({ type: "photo", key: ma.id, item: ma });
    }
    return rows;
};

export default function HomeGallery() {
    const params: ScrollParams = {
        order: "DESC",
        size: 10,
    }
    const sentinelRef = useRef<HTMLDivElement>(null);
    const { data, hasNextPage, fetchNextPage, isFetchingNextPage, status, error } = useInfiniteMediaAssets(params);
    const column = 3;

    const formattedData = useMemo(() => formatData(data?.pages.flatMap(page => page.items)), [data, column]);

    useEffect(() => {
        const sentinel = sentinelRef.current;
        if (!sentinel) return;
        const observer: IntersectionObserver = new IntersectionObserver((entries) => {
            if (entries[0].isIntersecting && hasNextPage)
                fetchNextPage();

        }, { rootMargin: "300px" });
        observer.observe(sentinel);
        return () => observer.disconnect();
    }, [hasNextPage, isFetchingNextPage]);

    return (
        <>
            {status === "pending" ? (
                <Spinner />
            ) : status === "error" ? (
                <p>{error.message}</p>
            ) : (
                <div className="grid w-full grid-cols-2 gap-1 sm:grid-cols-[repeat(auto-fill,minmax(150px,1fr))]">
                    <AnimatePresence>
                        {formattedData.map(row =>
                            row.type === "header" ? (
                                <div key={row.key} className="col-span-full mt-10 first:mt-0">
                                    {row.label}
                                </div>
                            ) : (
                                <MediaAssetCard key={row.key} ma={row.item} />
                            )
                        )}
                    </AnimatePresence>
                </div>
            )}
            {isFetchingNextPage && <Spinner />}
            <div ref={sentinelRef} className="h-0.5 w-full"></div>
        </>
    );
}
