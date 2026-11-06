import { Link } from "react-router-dom"; // ou le Link de votre routeur
import { motion } from "motion/react";
import {
    CheckIcon,
    FileWarningIcon,
    ImageIcon,
    PauseIcon,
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

export default function UploadRow({ item }: { item: UploadSession }) {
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