
import { useState } from "react";
import { Link } from "react-router-dom"; // ou le Link de votre routeur
import {
    CheckIcon,
    ChevronDownIcon,
    FileWarningIcon,
    ImageIcon,
    PauseIcon,
    PlayIcon,
    VideoIcon,
    XIcon,
} from "lucide-react";
import {
    Attachment,
    AttachmentAction,
    AttachmentActions,
    AttachmentContent,
    AttachmentDescription,
    AttachmentMedia,
    AttachmentTitle,
} from "@/components/ui/attachment";
import { Spinner } from "@/components/ui/spinner";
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

function getState(status: UploadSession["status"]) {
    switch (status) {
        case "LOADING":
            return "processing";
        case "UPLOADING":
            return "uploading";
        case "PAUSED":
            return "idle";
        case "FAILED":
            return "error";
        case "COMPLETE":
            return "done";
    }
}

function UploadRow({ item }: { item: UploadSession }) {
    const pause = useUploadStore(s => s.pause);
    const cancel = useUploadStore(s => s.cancel);
    const close = useUploadStore(s => s.close);

    const percent = getPercent(item);
    const TypeIcon = item.type === "VIDEO" ? VideoIcon : ImageIcon;

    const description =
        item.status === "FAILED"
            ? item.error ?? "Upload failed"
            : item.status === "COMPLETE"
                ? "Uploaded"
                : item.status === "PAUSED"
                    ? `Paused at ${percent}%`
                    : item.status === "LOADING"
                        ? "Preparing…"
                        : `Uploading · ${percent}%`;

    return (
        <li>
            <Attachment state={getState(item.status)} className="w-full rounded-none border-0">
                <AttachmentMedia>
                    {item.status === "LOADING" || item.status === "UPLOADING" ? (
                        <Spinner />
                    ) : item.status === "FAILED" ? (
                        <FileWarningIcon />
                    ) : item.status === "COMPLETE" ? (
                        <CheckIcon />
                    ) : (
                        <TypeIcon />
                    )}
                </AttachmentMedia>

                <AttachmentContent>
                    <AttachmentTitle>
                        {item.status === "COMPLETE" && item.assetId ? (
                            <Link
                                to={`${import.meta.env.VITE_API_URL}/media/${item.assetId}.jpg`}
                                className="hover:underline"
                            >
                                {item.name}
                            </Link>
                        ) : (
                            item.name
                        )}
                    </AttachmentTitle>
                    <AttachmentDescription>{description}</AttachmentDescription>
                    {item.status === "UPLOADING" && (
                        <Progress value={percent} className="mt-1 h-1.5" />
                    )}
                </AttachmentContent>

                <AttachmentActions>
                    {item.status === "UPLOADING" && (
                        <AttachmentAction
                            aria-label="Pause upload"
                            onClick={() => pause(item.id)}
                        >
                            <PauseIcon />
                        </AttachmentAction>
                    )}

                    {item.status === "COMPLETE" ? (
                        <AttachmentAction
                            aria-label="Remove from list"
                            onClick={() => close(item.id)}
                        >
                            <XIcon />
                        </AttachmentAction>
                    ) : (
                        item.status !== "LOADING" && (
                            <AttachmentAction
                                aria-label="Cancel upload"
                                onClick={() => cancel(item.id)}
                            >
                                <XIcon />
                            </AttachmentAction>
                        )
                    )}
                </AttachmentActions>
            </Attachment>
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
            />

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