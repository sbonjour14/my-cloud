import type { MediaAssetSummary } from "@/types";
import { Card, CardContent } from "@/components/ui/card";
import { Image as ImageIcon, Video } from "lucide-react";
import { useState } from "react";
import { useLongPress } from "@/hooks/useLongPress";
import { cn } from "cn";
import { Checkbox } from "../ui/checkbox";
import { AnimatePresence, motion } from "motion/react"
import { Skeleton } from "../ui/skeleton";
import { useNavigate } from "react-router-dom";

export default function MediaAssetCard({ ma, isSelectionMode, isSelected, toggleSelected }: { ma: MediaAssetSummary, isSelectionMode: boolean, isSelected: boolean, toggleSelected: (id: string) => void }) {

    const TypeIcon = ma.type === "VIDEO" ? Video : ImageIcon;
    const navigate = useNavigate();
    const [loaded, setLoaded] = useState(false);

    const getThumbnailUrl = () => {
        return import.meta.env.VITE_API_URL + '/media/' + ma.id + '/thumbnail';
    }

    const longPress = useLongPress({
        onLongPress: () => toggleSelected(ma.id),
        onClick: (e) => { e.stopPropagation(); if (isSelectionMode) toggleSelected(ma.id) },
        delay: 300
    });
    const handleClick = () => {
        if (isSelectionMode)
            toggleSelected(ma.id);
        else
            navigate(`/media/${ma.id}`);
    };

    return (
        <Card
            {...longPress}
            className="group w-full min-w-0 cursor-pointer gap-0 rounded-none border-0 p-0! shadow-none ring-0! select-none [-webkit-touch-callout:none]"
            onClick={() => handleClick()}
        >
            <CardContent className="border-0! p-0! ring-0!">
                <div className="relative aspect-square w-full overflow-hidden bg-background">
                    {ma.type === "VIDEO" && ma.hasThumbnail && (
                        <div className="pointer-events-none absolute right-1 bottom-1 z-20 flex items-center rounded-full bg-black/60 p-1 text-white">
                            <Video className="size-3.5" />
                        </div>
                    )}
                    <div className="absolute top-0 left-0 z-30 flex items-start gap-2.5 bg-transparent px-1 py-1.5 sm:h-16 sm:py-2">
                        <AnimatePresence>
                            {isSelectionMode && (
                                <motion.div
                                    initial={{ opacity: 0 }}
                                    animate={{ opacity: 1 }}
                                    exit={{ opacity: 0 }}
                                    transition={{ duration: 0.3 }}
                                >
                                    <Checkbox checked={isSelected} className={"pointer-events-none"}/>
                                </motion.div>
                            )}
                        </AnimatePresence>
                    </div>
                    {ma.hasThumbnail ? (
                        <>
                            {!loaded && <Skeleton className="absolute inset-0 size-full rounded-none" />}
                            <img
                                src={getThumbnailUrl()}
                                alt=""
                                decoding="async"
                                onLoad={() => setLoaded(true)}
                                className={cn(
                                    "size-full object-cover transition duration-300",
                                    loaded ? "opacity-100" : "opacity-0",
                                    isSelectionMode ? "scale-90 rounded group-hover:scale-90" : "group-hover:scale-105"
                                )}
                            />
                        </>
                    ) : (
                        <div className="flex size-full items-center justify-center">
                            <TypeIcon className="size-1/4 text-muted-foreground/40" strokeWidth={1.25} />
                        </div>
                    )}
                </div>
            </CardContent>
        </Card>
    );
}