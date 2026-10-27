import { useEffect, useMemo, useRef } from "react";
import { useVirtualizer } from "@tanstack/react-virtual";
import { useInfiniteMediaAssets } from "@/hooks/mediaAsset/useInfiniteMediaAssets";
import { useGridColumns } from "@/hooks/useGridColumns";
import { type ScrollParams } from "@/types";
import { Spinner } from "../ui/spinner";
import MediaAssetCard from "./media-asset-card";
import { cn } from "cn";
import { FolderIcon } from "lucide-react";
import { useAlbum } from "@/hooks/album/useAlbum";

const params: ScrollParams = {
    order: "ASC",
    size: 30,
};

const formatter = new Intl.DateTimeFormat("en-US", {
    month: "long",
    year: "numeric",
    timeZone: "UTC",
});

const toLabel = (takenAt: string) =>
    formatter.format(new Date(`${takenAt.substring(0, 7)}-01T00:00:00Z`));

export default function HomeGallery({selectedItems, isSelectionMode, toggle}: {selectedItems:Set<string>, isSelectionMode: boolean, toggle: (id:string) => void}) {
    const parentRef = useRef<HTMLDivElement>(null);
    const { ref, columns } = useGridColumns();
    
    const { data, hasNextPage, fetchNextPage, isFetchingNextPage, status, error } = useInfiniteMediaAssets(params);

	const {data:albums} = useAlbum();
    const items = useMemo(() => data?.pages.flatMap((page) => page.items) ?? [], [data]);
    const rowCount = Math.ceil(items.length / columns);

    const virtualizer = useVirtualizer({
        count: rowCount,
        getScrollElement: () => parentRef.current,
        estimateSize: () => 200,
        overscan: 5,
    });

    const virtualItems = virtualizer.getVirtualItems();
    const lastIndex = virtualItems[virtualItems.length - 1]?.index ?? -1;

    useEffect(() => {
        if (lastIndex >= rowCount - 1 && hasNextPage && !isFetchingNextPage) {
            fetchNextPage();
        }
    }, [lastIndex, rowCount, hasNextPage, isFetchingNextPage, fetchNextPage]);

    if (status === "pending") return <div className="w-full h-screen flex justify-center items-center"><Spinner /></div>
    if (status === "error") return <p>{error.message}</p>;

    const firstVisibleRow = virtualizer.range?.startIndex ?? 0;
    const firstVisibleItem = items[firstVisibleRow * columns];
    const currentLabel = firstVisibleItem ? toLabel(firstVisibleItem.takenAt) : "";

    return (
        <div ref={ref} className="w-full h-full px-1">

            <div ref={parentRef} className="h-full overflow-auto">
                {albums && albums.length > 0 && <div className="grid grid-cols-[repeat(auto-fill,minmax(170px,1fr))] gap-3 p-4">
                    {albums.map((a) => (
                        <button
                            key={a.id}
                            type="button"
                            className="group flex items-center gap-3 rounded-xl border bg-blue-50 px-4 py-3 text-left transition hover:bg-blue-100 hover:shadow-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-blue-500"
                        >
                            <FolderIcon className="size-6 shrink-0 text-gray-600 group-hover:text-blue-600" />
                            <span className="min-w-0 flex-1 truncate text-sm font-medium">{a.name}</span>
                        </button>
                    ))}
                </div>
                }
                {items.length > 0 &&
                    <div className={cn("sticky z-10 h-10 bg-background/90 px-1 py-2 font-medium backdrop-blur top-0")}>
                        {currentLabel}
                    </div>}
                <div style={{ height: virtualizer.getTotalSize(), width: "100%", position: "relative" }}>
                    {virtualItems.map((vr) => (
                        <div
                            key={vr.key}
                            data-index={vr.index}
                            ref={virtualizer.measureElement}
                            className="absolute top-0 left-0 w-full"
                            style={{ transform: `translateY(${vr.start}px)` }}
                        >
                            <div
                                className="grid gap-1 pb-1"
                                style={{ gridTemplateColumns: `repeat(${columns}, minmax(0, 1fr))` }}
                            >
                                {items.slice(vr.index * columns, (vr.index + 1) * columns).map((ma) => (
                                    <MediaAssetCard isSelected={selectedItems.has(ma.id)} isSelectionMode={isSelectionMode} toggleSelected={toggle} key={ma.id} ma={ma} />
                                ))}
                            </div>
                        </div>
                    ))}
                </div>
                {isFetchingNextPage && <Spinner />}
            </div>
        </div>
    );
}