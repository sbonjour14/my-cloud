import { useState } from "react";
import {
    CheckIcon,
    ChevronDownIcon,
    ImageIcon,
    Link,
    Loader2Icon,
    PauseIcon,
    VideoIcon,
    XIcon,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import {
    Collapsible,
    CollapsibleContent,
    CollapsibleTrigger,
} from "@/components/ui/collapsible";
import { Progress } from "@/components/ui/progress";
import { cn } from "@/lib/utils";
import { useUploadStore, type UploadSession } from "@/stores/UploadStore";

function getPercent(item: UploadSession) {
    if (item.totalSize === 0) return 0;
    return Math.round((item.uploadedSize / item.totalSize) * 100);
}

function UploadRow({ item }: { item: UploadSession }) {
    const pause = useUploadStore(s => s.pause);
    const cancel = useUploadStore(s => s.cancel);
    const close = useUploadStore(s => s.close);

    const percent = getPercent(item);
    const TypeIcon = item.type === "VIDEO" ? VideoIcon : ImageIcon;

    return (
        <li className="flex items-center gap-3 px-4 py-3 z-100">
            <TypeIcon className="size-4 shrink-0 text-muted-foreground" />

            <div className="min-w-0 flex-1 space-y-1.5">
                {item.status === "COMPLETE" && item.assetId ? (
                    <Link
                        to={`${import.meta.env.VITE_API_URL}/media/${item.assetId}.jpg`}
                        className="block truncate text-sm font-medium hover:underline"
                    >
                        {item.name}
                    </Link>
                ) : (
                    <p className="truncate text-sm font-medium">{item.name}</p>
                )}

                {item.status === "FAILED" ? (
                    <p className="truncate text-xs text-destructive">{item.error ?? "Upload failed"}</p>
                ) : item.status === "COMPLETE" ? (
                    <p className="text-xs text-muted-foreground">Uploaded</p>
                ) : item.status === "PAUSED" ? (
                    <p className="text-xs text-muted-foreground">Paused at {percent}%</p>
                ) : item.status === "LOADING" ? (
                    <p className="text-xs text-muted-foreground">Preparing…</p>
                ) : (
                    <Progress value={percent} className="h-1.5" />
                )}
            </div>

            <div className="flex shrink-0 items-center">
                {item.status === "LOADING" && (
                    <Loader2Icon className="mx-2 size-4 animate-spin text-muted-foreground" />
                )}

                {item.status === "UPLOADING" && (
                    <Button
                        variant="ghost"
                        size="icon"
                        className="size-8"
                        aria-label="Pause upload"
                        onClick={() => pause(item.id)}
                    >
                        <PauseIcon className="size-4" />
                    </Button>
                )}

                {item.status === "COMPLETE" && (
                    <>
                        <CheckIcon className="mx-2 size-4 text-primary" />
                        <Button
                            variant="ghost"
                            size="icon"
                            className="size-8 cursor-pointer"
                            aria-label="Remove from list"
                            onClick={() => {console.log("close");
                             close(item.id)}}
                        >
                            <XIcon className="size-4" />
                        </Button>
                    </>
                )}

                {(item.status === "UPLOADING" ||
                    item.status === "PAUSED" ||
                    item.status === "FAILED") && (
                        <Button
                            variant="ghost"
                            size="icon"
                            className="size-8"
                            aria-label="Cancel upload"
                            onClick={() => cancel(item.id)}
                        >
                            <XIcon className="size-4" />
                        </Button>
                    )}
            </div>
        </li>
    );
}

export default function UploadPanel({ className }: { className?: string }) {
    const uploads = useUploadStore(s => s.uploads);
    const [open, setOpen] = useState(true);

    if (uploads.length === 0) return null;

    const done = uploads.filter(i => i.status === "COMPLETE").length;
    const failed = uploads.filter(i => i.status === "FAILED").length;
    const active = uploads.length - done - failed;

    const title =
        active > 0
            ? `Uploading ${active} file${active > 1 ? "s" : ""}`
            : failed > 0
                ? `${failed} upload${failed > 1 ? "s" : ""} failed`
                : `${done} upload${done > 1 ? "s" : ""} complete`;

    return (
        <Collapsible
            open={open}
            onOpenChange={setOpen}
            className={cn(
                "fixed bottom-4 left-4 z-50 w-80 overflow-hidden rounded-xl border bg-background shadow-lg",
                className
            )}
        >
            <CollapsibleTrigger
                render={

                    <button
                        type="button"
                        className="flex w-full items-center justify-between gap-2 px-4 py-3 text-left text-sm font-medium hover:bg-muted/50"
                    >
                        <span className="truncate">{title}</span>
                        <ChevronDownIcon
                            className={cn(
                                "size-4 shrink-0 text-muted-foreground transition-transform duration-200",
                                !open && "rotate-180"
                            )}
                        />
                    </button>

                }
            >
            </CollapsibleTrigger>

            <CollapsibleContent>
                <ul className="max-h-72 divide-y overflow-y-auto border-t">
                    {uploads.map(item => (
                        <UploadRow key={item.id} item={item} />
                    ))}
                </ul>
            </CollapsibleContent>
        </Collapsible>
    );
}