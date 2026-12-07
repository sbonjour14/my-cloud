import { motion } from "motion/react";
import { TrashIcon, XIcon, } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { useShallow } from "zustand/react/shallow"
import { useSelect } from "@/stores/SelectionStore";
import { useDeleteMediaAsset } from "@/hooks/mediaAsset";
import ConfirmDialog from "./dialogs/confirm-dialog";

export default function SelectionBar({ currentAlbum }: { currentAlbum?: string }) {
    const { selected, visibles, toggleAll, closeSelectBar } = useSelect(useShallow(s => ({ selected: s.selected, visibles: s.visibleIds, toggleAll: s.toggleAll, closeSelectBar: s.close })))
    const total = visibles.length;
    const count = selected.size;
    const allSelected = total > 0 && count === total;

    const { deleteAsset } = useDeleteMediaAsset();
    const onDelete = () => {
        selected.forEach(id => deleteAsset({ id, albumId: currentAlbum }))
        closeSelectBar();
    }
    return (
        <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.2 }}
            className="h-full w-full bg-background"
        >
            <div className="flex h-full items-center gap-3 px-4">
                <div className="flex flex-row items-center">
                    <Button variant="ghost" size="icon" onClick={closeSelectBar}>
                        <XIcon />
                    </Button>
                    <Checkbox
                        checked={allSelected}
                        indeterminate={count > 0 && !allSelected}
                        onCheckedChange={toggleAll}
                    />
                </div>
                <span className="flex-1 font-medium">{count} selected</span>
                <ConfirmDialog
                    trigger={<TrashIcon/>}
                    actionLabel="Delete"
                    description="You cannot undo this action. Every picture selected will be deleted."
                    action={async () => onDelete()}
                />
            </div>
        </motion.div>
    )
};