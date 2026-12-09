import type { MediaAsset, MediaAssetSummary } from "@/types"
import { Carousel, CarouselContent, CarouselItem, CarouselNext, CarouselPrevious, type CarouselApi } from "./ui/carousel"
import { Dialog, DialogContent, DialogDescription, DialogTitle } from "./ui/dialog"
import { Skeleton } from "./ui/skeleton"
import { Spinner } from "./ui/spinner"
import { fileUrl } from "@/lib/axios"
import { useEffect, useState } from "react"
import { useMediaAsset } from "@/hooks/mediaAsset/useMediaAsset"
import { cn } from "cn"

type MediaViewerProps = {
    open: boolean
    initIndex: number
    items: MediaAssetSummary[]
    isFetchingNext: boolean
    hasNext: boolean
    fetchNextPage: () => void
    onClose: () => void
    onExited: () => void
}

const thumbnailUrl = (id: string) => import.meta.env.VITE_API_URL + "/media/" + id + "/thumbnail"

function Slide({ ma, media, isCurrent }: { ma: MediaAssetSummary; media?: MediaAsset; isCurrent: boolean }) {
    const [loaded, setLoaded] = useState(false);

    if (isCurrent && ma.type === "VIDEO" && media) {
        return <video src={fileUrl(media.url)} controls autoPlay className="size-full object-contain" />
    }

    return (
        <div className="relative size-full">
            {ma.hasThumbnail && (
                <img
                    src={thumbnailUrl(ma.id)}
                    alt=""
                    className="size-full object-contain"
                />
            )}
            {isCurrent && media && ma.type !== "VIDEO" && (
                <img
                    src={fileUrl(media.url)}
                    alt={media.filename}
                    onLoad={() => setLoaded(true)}
                    className={cn(
                        "absolute inset-0 size-full object-contain transition-opacity duration-300",
                        loaded ? "opacity-100" : "opacity-0"
                    )}
                />
            )}
            {isCurrent && ma.type !== "VIDEO" && (!media || !loaded) && !ma.hasThumbnail && (
                <Spinner className="absolute inset-0 m-auto" />
            )}
        </div>
    )
}

export default function MediaViewer({ open, onExited, initIndex, items, isFetchingNext, hasNext, fetchNextPage, onClose }: MediaViewerProps) {
    const [api, setApi] = useState<CarouselApi>();
    const [idx, setIdx] = useState(initIndex);

    const { data: media } = useMediaAsset(items[idx].id);

    useEffect(() => {
        if (!api) return;
        const onSelect = () => setIdx(api.selectedScrollSnap());
        api.on("select", onSelect);
        return () => {
            api.off("select", onSelect);
        };
    }, [api]);

    useEffect(() => {
        if (idx >= items.length - 3 && hasNext && !isFetchingNext) {
            fetchNextPage();
        }
    }, [idx, items.length, hasNext, isFetchingNext, fetchNextPage]);

    return (
        <Dialog
            open={open}
            onOpenChange={(o) => { if (!o) onClose(); }}
            onOpenChangeComplete={(o) => { if (!o) onExited(); }}
        >
            <DialogContent className="flex h-[95dvh] w-[95vw] max-w-none flex-col gap-2 sm:max-w-5xl">
                <div className="shrink-0">
                    <DialogTitle className="truncate text-sm font-medium">
                        {media?.filename ?? <Skeleton className="h-4 w-40" />}
                    </DialogTitle>
                    <DialogDescription>
                        {idx + 1} / {items.length}{hasNext ? "+" : ""}
                    </DialogDescription>
                </div>

                <Carousel
                    setApi={setApi}
                    opts={{ startIndex: initIndex }}
                    className="min-h-0 flex-1 **:data-[slot=carousel-content]:h-full"
                >
                    <CarouselContent className="ml-0 h-full">
                        {items.map((ma, i) => (
                            <CarouselItem key={ma.id} className="h-full pl-0">
                                {Math.abs(i - idx) <= 1 && (
                                    <Slide ma={ma} media={i === idx ? media : undefined} isCurrent={i === idx} />
                                )}
                            </CarouselItem>
                        ))}
                    </CarouselContent>
                    <CarouselPrevious />
                    <CarouselNext />
                </Carousel>
            </DialogContent>
        </Dialog>
    )
}