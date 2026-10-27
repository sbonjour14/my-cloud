import { useAlbum } from "@/hooks/album/useAlbum";
import { useInfiniteMediaAssets } from "@/hooks/mediaAsset/useInfiniteMediaAssets";
import { useGridColumns } from "@/hooks/useGridColumns";
import type { AlbumCrumb, ScrollParams } from "@/types";
import { useVirtualizer } from "@tanstack/react-virtual";
import { cn } from "cn";
import { FolderIcon, TrashIcon } from "lucide-react";
import { Fragment, useEffect, useMemo, useRef, useState } from "react";
import MediaAssetCard from "./media-asset/media-asset-card";
import { Spinner } from "./ui/spinner";
import { useDeleteMediaAsset } from "@/hooks/mediaAsset";
import { AnimatePresence } from "motion/react";
import SelectionBar from "./selection-bar";
import { Breadcrumb, BreadcrumbItem, BreadcrumbLink, BreadcrumbList, BreadcrumbPage, BreadcrumbSeparator } from "./ui/breadcrumb";
import { Button } from "./ui/button";
import { useDeleteAlbum } from "@/hooks/album/useDeleteAlbum";
import type { AlbumSummary } from "@/types/album";




const formatter = new Intl.DateTimeFormat("en-US", {
    month: "long",
    year: "numeric",
    timeZone: "UTC",
});

const toLabel = (takenAt: string) =>
    formatter.format(new Date(`${takenAt.substring(0, 7)}-01T00:00:00Z`));

type GalleryProps = {
    currentAlbum: string;
    path: AlbumCrumb[];
    onOpenAlbum: (album: AlbumCrumb) => void;
    onNavigate: (index: number) => void;
    onRoot: () => void;
};

export function Gallery({ currentAlbum, path, onOpenAlbum, onNavigate, onRoot }: GalleryProps) {
    const [selected, setSelected] = useState<Set<string>>(new Set());
    const [isSelectionMode, setIsSelectonMode] = useState<boolean>(false);
    const toggle = (id: string) => setSelected((prev) => {
        const next = new Set(prev);
        if (next.has(id)) next.delete(id);
        else next.add(id);
        return next;
    });
    const params: ScrollParams = {
        order: "ASC",
        size: 30,
        albumId: currentAlbum,
    };

    const parentRef = useRef<HTMLDivElement>(null);
    const { ref, columns } = useGridColumns();

    const { data, hasNextPage, fetchNextPage, isFetchingNextPage, status, error } = useInfiniteMediaAssets(params);
    const allIds = data?.pages.flatMap((p) => p.items.map((i) => i.id)) ?? [];
    const toggleAll = () =>
        setSelected(selected.size === allIds.length ? new Set() : new Set(allIds));

    const { data: albums } = useAlbum(currentAlbum);
    const items = useMemo(() => data?.pages.flatMap((page) => page.items) ?? [], [data]);
    const rowCount = Math.ceil(items.length / columns);

    const unselectAll = () => setSelected(new Set())

    const { deleteAsset } = useDeleteMediaAsset();
    const { mutateAsync: deleteAlbum, isPending } = useDeleteAlbum();


    useEffect(() => {
        if (selected.size > 0)
            setIsSelectonMode(true);

    }, [selected]);

    useEffect(() => {
        parentRef.current?.scrollTo({ top: 0 });
        setSelected(new Set());
        setIsSelectonMode(false);
    }, [currentAlbum]);

    const onClose = () => {
        unselectAll();
        setIsSelectonMode(false);
    }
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

    async function handleDeleteAlbum(a: AlbumSummary) {
        try {
            await deleteAlbum(a);

        } catch (error) {
            alert("Error !");
        }
    };

    return (
        <>
            <div className="flex flex-1 px-2">
                <Breadcrumb>
                    <BreadcrumbList>
                        <BreadcrumbItem>
                            <BreadcrumbLink render={<button type="button" onClick={onRoot} />}>
                                Home
                            </BreadcrumbLink>
                        </BreadcrumbItem>

                        {path.map((crumb, index) => {
                            const isLast = index === path.length - 1;
                            return (
                                <Fragment key={crumb.id}>
                                    <BreadcrumbSeparator />
                                    <BreadcrumbItem>
                                        {isLast ? (
                                            <BreadcrumbPage>{crumb.label}</BreadcrumbPage>
                                        ) : (
                                            <BreadcrumbLink
                                                render={<button type="button" onClick={() => onNavigate(index)} />}
                                            >
                                                {crumb.label}
                                            </BreadcrumbLink>
                                        )}
                                    </BreadcrumbItem>
                                </Fragment>
                            );
                        })}
                    </BreadcrumbList>
                </Breadcrumb>
            </div>
            <AnimatePresence>
                {isSelectionMode && <SelectionBar
                    count={selected.size}
                    total={allIds.length}
                    onToggleAll={toggleAll}
                    onDelete={() => {
                        selected.forEach((id) => deleteAsset({ id: id, albumId: currentAlbum }));
                        setSelected(new Set())
                        setIsSelectonMode(false);
                    }}
                    onClose={onClose}
                />}
            </AnimatePresence>
            <div ref={ref} className="w-full h-full px-1">

                <div ref={parentRef} className="h-full overflow-auto">
                    {albums && albums.length > 0 && <div className="grid grid-cols-[repeat(auto-fill,minmax(170px,1fr))] gap-3 p-4">
                        {albums.map((a) => (
                            <div
                                key={a.id}
                                className="flex relative items-center gap-3 rounded-xl border bg-blue-50 px-4 py-3 text-left transition hover:bg-blue-100 hover:shadow-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-blue-500"
                                onClick={() => onOpenAlbum({ id: a.id, label: a.name })}
                            >
                                <FolderIcon className="size-6 shrink-0 text-gray-600 group-hover:text-blue-600" />
                                <span className="min-w-0 flex-1 truncate text-sm font-medium">{a.name}</span>
                                <Button
                                    variant="destructive"
                                    disabled={isPending}
                                    onClick={(e) => {
                                        e.stopPropagation();
                                        if (isPending) return;
                                        handleDeleteAlbum(a);
                                    }}
                                >
                                    <TrashIcon />
                                </Button>
                            </div>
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
                                        <MediaAssetCard isSelected={selected.has(ma.id)} isSelectionMode={isSelectionMode} toggleSelected={toggle} key={ma.id} ma={ma} />
                                    ))}
                                </div>
                            </div>
                        ))}
                    </div>
                    {isFetchingNextPage && <Spinner />}
                </div>
            </div>
        </>
    );
}