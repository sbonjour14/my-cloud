import { useAlbum } from "@/hooks/album/useAlbum";
import { useInfiniteMediaAssets } from "@/hooks/mediaAsset/useInfiniteMediaAssets";
import { useGridColumns } from "@/hooks/useGridColumns";
import type { AlbumCrumb, ScrollParams } from "@/types";
import { useVirtualizer } from "@tanstack/react-virtual";
import { cn } from "cn";
import { FolderIcon, TrashIcon } from "lucide-react";
import { Fragment, useEffect, useMemo, useRef, useState} from "react";
import MediaAssetCard from "./media-asset/media-asset-card";
import { Spinner } from "./ui/spinner";
import { Breadcrumb, BreadcrumbItem, BreadcrumbLink, BreadcrumbList, BreadcrumbPage, BreadcrumbSeparator } from "./ui/breadcrumb";
import { useDeleteAlbum } from "@/hooks/album/useDeleteAlbum";
import { useSelect } from "@/stores/SelectionStore";
import { useShallow } from "zustand/react/shallow";
import ConfirmDialog from "./dialogs/confirm-dialog";
import MediaViewer from "./media-viewer";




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

    const { selected, toggle, isSelectionMode, setIsSelectionMode, clearSelection, setVisibleIds } = useSelect(useShallow(s => ({
        selected: s.selected,
        toggle: s.toggle,
        isSelectionMode: s.isSelectionMode,
        setIsSelectionMode: s.setSelectionMode,
        clearSelection: s.close,
        setVisibleIds: s.setVisibleIds
    })));

    const params: ScrollParams = {
        order: "DESC",
        size: 30,
        albumId: currentAlbum,
    };

    const [viewerOpen, setViewerOpen] = useState(false);
    const [openIndex, setOpenIndex] = useState<number | null>(null);

    const parentRef = useRef<HTMLDivElement>(null);
    const { ref, columns } = useGridColumns();

    const { data, hasNextPage, fetchNextPage, isFetchingNextPage, status, error, isPlaceholderData } = useInfiniteMediaAssets(params);

    const { data: albums, isPlaceholderData: isPlaceholderDataAlbum } = useAlbum(currentAlbum);
    const items = useMemo(() => data?.pages.flatMap((page) => page.items) ?? [], [data]);
    const rowCount = Math.ceil(items.length / columns);

    const { mutateAsync: deleteAlbum, isPending, variables } = useDeleteAlbum();

    const isTransitioning = isPlaceholderData || isPlaceholderDataAlbum;

    useEffect(() => {
        if (selected.size > 0)
            setIsSelectionMode(true);
    }, [selected, setIsSelectionMode]);

    useEffect(() => {
        if(isTransitioning) return;
        parentRef.current?.scrollTo({ top: 0 });   
        clearSelection();
    }, [currentAlbum, isTransitioning, clearSelection]);

    useEffect(() => {
        if(isTransitioning) return;
        setVisibleIds(items.map(ma => ma.id));
    }, [items, isTransitioning]);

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


    const openCarrousel = (id: string) => {
        if(isSelectionMode)
            return;
        const index:number = items.findIndex(ma => ma.id === id);

        if(index === -1)
            return;

        setOpenIndex(index);
        setViewerOpen(true);
    }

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
            <div ref={ref} className="w-full h-full px-1">

                <div ref={parentRef} className={cn("h-full overflow-auto transition-opacity", isTransitioning && "opacity-50 pointer-events-none")}>
                    {albums && albums.length > 0 && <div className="grid grid-cols-[repeat(auto-fill,minmax(170px,1fr))] gap-3 p-4">
                        {albums.map((a) => (
                            <div
                                key={a.id}
                                className="cursor-pointer flex bg-muted relative items-center gap-3 rounded-xl border px-4 py-3 text-left transition "
                                onClick={() => onOpenAlbum({ id: a.id, label: a.name })}
                            >
                                <FolderIcon className="size-6 shrink-0" />
                                <span className="min-w-0 flex-1 truncate text-sm font-medium">{a.name}</span>
                                <div onClick={e => e.stopPropagation()}>
                                    <ConfirmDialog
                                        action={async () => {
                                            await deleteAlbum(a);
                                        }}
                                        actionLabel="Delete"
                                        trigger={<TrashIcon />}
                                        description="You can not undo this action, every pictures in this album will be deleted."
                                        disabled={isPending && variables.id === a.id}
                                    />
                                </div>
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
                                        <MediaAssetCard onClick={() => openCarrousel(ma.id)}isSelected={selected.has(ma.id)} isSelectionMode={isSelectionMode} toggleSelected={toggle} key={ma.id} ma={ma} />
                                    ))}
                                </div>
                            </div>
                        ))}
                    </div>
                    {isFetchingNextPage && <Spinner />}
                </div>
                {openIndex !== null && (
                    <MediaViewer
                        open={viewerOpen}
                        initIndex={openIndex}
                        items={items}
                        hasNext={hasNextPage}
                        isFetchingNext={isFetchingNextPage}
                        fetchNextPage={() => fetchNextPage()}
                        onClose={() => setViewerOpen(false)}
                        onExited={() => setOpenIndex(null)}
                    />
                )}
            </div>
        </>
    );
}