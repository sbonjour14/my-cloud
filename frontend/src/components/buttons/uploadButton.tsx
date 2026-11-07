import { useEffect, useRef, useState } from "react";
import { FolderPlusIcon, ImagesIcon, PlusIcon } from "lucide-react";
import { Button } from "../ui/button";
import { cn } from "cn";
import { CreateAlbumDialog } from "../dialogs/create-album-dialog";
import { useUploadStore } from "@/stores/UploadStore";

export default function UploadButton({ albumId, className }: { albumId?: string, className?: string }) {
    const upload = useUploadStore(s => s.upload);
    const [open, setOpen] = useState(false);
    const [openDialog, setOpenDialog] = useState(false);
    const wrapperRef = useRef<HTMLDivElement>(null);
    const inputref = useRef<HTMLInputElement>(null);

    useEffect(() => {
        if (!open || openDialog) return;
        const onPointerDown = (e: PointerEvent) => {
            if (!wrapperRef.current?.contains(e.target as Node)) setOpen(false);
        };
        document.addEventListener("pointerdown", onPointerDown);
        return () => document.removeEventListener("pointerdown", onPointerDown);
    }, [open, openDialog]);

    const handleFileChange = (event: React.ChangeEvent<HTMLInputElement>) => {
        const files = event.target.files;
        if (!files || files.length === 0) return;

        for (const file of files) {
            upload(file, albumId);
        }

        event.target.value = "";
        setOpen(false);
    };

    const handleFileClick = (e: React.MouseEvent) => {
        e.preventDefault();
        inputref.current?.click();
    }

    const itemClass = () =>
        cn(
            "flex origin-bottom-right items-center gap-3 transition-all duration-300 ease-out",
            open
                ? "translate-y-0 scale-100 opacity-100"
                : "pointer-events-none translate-y-4 scale-75 opacity-0"
        );

    return (
        <>
            <input
                ref={inputref}
                type="file"
                multiple
                accept="image/*,video/*"
                onChange={handleFileChange}
                className="hidden"
            />

            <div ref={wrapperRef} className={cn("relative z-50 flex flex-col items-end", className)}>
                <div className="absolute bottom-full right-0 mb-3 flex flex-col items-end gap-3">
                    <div className={itemClass()} style={{ transitionDelay: open ? "70ms" : "0ms" }}>
                        <span className="rounded-full border bg-background/80 px-3 py-1.5 text-sm font-medium shadow-lg backdrop-blur">
                            Album
                        </span>
                        <Button
                            variant="default"
                            tabIndex={open ? 0 : -1}
                            className="size-12 rounded-2xl shadow-lg shadow-primary/30 transition-transform hover:scale-110 active:scale-95"
                            onClick={() => setOpenDialog(true)}
                        >
                            <FolderPlusIcon className="size-5!" />
                        </Button>
                    </div>

                    <div className={itemClass()}>
                        <span className="rounded-full border bg-background/80 px-3 py-1.5 text-sm font-medium shadow-lg backdrop-blur">
                            Images Videos
                        </span>
                        <Button
                            variant="default"
                            tabIndex={open ? 0 : -1}
                            onClick={handleFileClick}
                            className="size-12 rounded-2xl shadow-lg shadow-primary/30 transition-transform hover:scale-110 active:scale-95"
                        >
                            <ImagesIcon className="size-5!" />
                        </Button>
                    </div>
                </div>

                <Button
                    variant="default"
                    onClick={() => setOpen((v) => !v)}
                    className="size-18 rounded-2xl shadow-xl shadow-primary/30 transition-transform duration-300 hover:scale-105 active:scale-95"
                >
                    <PlusIcon
                        className={cn(
                            "size-8! transition-transform duration-300 ease-out",
                            open && "rotate-135"
                        )}
                    />
                </Button>
            </div>
            <CreateAlbumDialog albumId={albumId} open={openDialog} onOpenChange={setOpenDialog} onCreate={() => setOpen(false)} />
        </>
    );
}