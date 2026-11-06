import { useState } from "react";
import { AnimatePresence, motion } from "motion/react";
import { ChevronDownIcon, Trash2Icon } from "lucide-react";
import { cn } from "@/lib/utils";
import { useUploadStore, type UploadSession } from "@/stores/UploadStore";
import UploadRow from "./upload-row";

type UploadPanelProps = { className?: string };

function UploadPanelContent({
    uploads,
    className,
}: UploadPanelProps & { uploads: UploadSession[] }) {
    const cancel = useUploadStore(s => s.cancel);
    const close = useUploadStore(s => s.close);
    const [open, setOpen] = useState(true);

    const done = uploads.filter(i => i.status === "COMPLETE").length;
    const failed = uploads.filter(i => i.status === "FAILED").length;
    const active = uploads.length - done - failed;

    const title =
        active > 0
            ? `Uploading ${active} file${active > 1 ? "s" : ""}`
            : failed > 0
                ? `${failed} upload${failed > 1 ? "s" : ""} failed`
                : `${done} upload${done > 1 ? "s" : ""} complete`;

    const clearAll = () => {
        [...uploads].forEach(item => {
            if (item.status === "COMPLETE") close(item.id);
            else cancel(item.id);
        });
    };

    return (
        <motion.div
            initial={{ x: "120%" }}
            animate={{
                x: 0,
                transition: { type: "spring", stiffness: 180, damping: 15, mass: 0.9 },
            }}
            exit={{
                x: ["0%", "-10%", "130%"],
                transition: {
                    duration: 0.5,
                    times: [0, 0.3, 1],
                    ease: ["easeOut", "easeIn"],
                },
            }}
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

export default function UploadPanel({ className }: UploadPanelProps) {
    const uploads = useUploadStore(s => s.uploads);

    return (
        <AnimatePresence>
            {uploads.length > 0 && (
                <UploadPanelContent
                    key="upload-panel"
                    uploads={uploads}
                    className={className}
                />
            )}
        </AnimatePresence>
    );
}