import { useState } from "react";
import { Link } from "react-router-dom"; // ou le Link de votre routeur
import { AnimatePresence, motion } from "motion/react";
import {
    CheckIcon,
    ChevronDownIcon,
    FileWarningIcon,
    ImageIcon,
    PauseIcon,
    Trash2Icon,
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
        <motion.li
            layout="position"
            initial={{ opacity: 0, y: 16 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -16 }}
            transition={{ duration: 0.2, ease: "easeOut" }}
        >
            <Attachment
                state={getState(item.status)}
                className="w-full gap-2 rounded-none border-0 px-3 py-2 text-xs [&_svg]:size-3.5"
            >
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
                    <AttachmentTitle className="truncate text-xs">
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
                    <AttachmentDescription className="text-[11px]">
                        {description}
                    </AttachmentDescription>
                    {item.status === "UPLOADING" && (
                        <Progress value={percent} className="mt-1 h-1" />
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
        </motion.li>
    );
}

export default function UploadPanel({ className }: { className?: string }) {
    const uploads = useUploadStore(s => s.uploads);
    const cancel = useUploadStore(s => s.cancel);
    const close = useUploadStore(s => s.close);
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

    // Termine : retire de la liste. En cours / en pause / échoué : annule.
    const clearAll = () => {
        [...uploads].forEach(item => {
            if (item.status === "COMPLETE") close(item.id);
            else cancel(item.id);
        });
    };

    return (
        <motion.div
            layout
            initial={{ opacity: 0, y: -16 }}
            animate={{ opacity: 1, y: 0 }}
            className={cn(
                "fixed right-3 top-[calc(env(safe-area-inset-top)+4.5rem)] z-50 w-64 overflow-hidden rounded-lg border bg-card text-card-foreground shadow-lg",
                className
            )}
        >
            <div className="flex items-center">
                <button
                    type="button"
                    onClick={() => setOpen(o => !o)}
                    aria-expanded={open}
                    className="flex min-w-0 flex-1 items-center justify-between gap-2 px-3 py-2 text-left text-xs font-medium hover:bg-muted/50"
                >
                    <span className="truncate">{title}</span>
                    <ChevronDownIcon
                        className={cn(
                            "size-3.5 shrink-0 text-muted-foreground transition-transform duration-300",
                            !open && "rotate-180"
                        )}
                    />
                </button>

                <button
                    type="button"
                    onClick={clearAll}
                    aria-label="Clear all uploads"
                    title="Clear all"
                    className="flex shrink-0 items-center gap-1 self-stretch border-l px-2.5 text-[11px] font-medium text-muted-foreground hover:bg-muted/50 hover:text-destructive"
                >
                    <Trash2Icon className="size-3.5" />
                    Clear
                </button>
            </div>

            <AnimatePresence initial={false}>
                {open && (
                    <motion.div
                        key="content"
                        initial={{ height: 0, opacity: 0 }}
                        animate={{ height: "auto", opacity: 1 }}
                        exit={{ height: 0, opacity: 0 }}
                        transition={{ duration: 0.25, ease: [0.4, 0, 0.2, 1] }}
                        className="overflow-hidden"
                    >
                        <ul className="max-h-56 divide-y overflow-y-auto border-t">
                            <AnimatePresence initial={false} mode="popLayout">
                                {uploads.map(item => (
                                    <UploadRow key={item.id} item={item} />
                                ))}
                            </AnimatePresence>
                        </ul>
                    </motion.div>
                )}
            </AnimatePresence>
        </motion.div>
    );
}