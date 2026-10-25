import { motion } from "motion/react";
import { TrashIcon, XIcon, } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";

export default function SelectionBar({ count, total, onToggleAll, onDelete, onClose }: {
    count: number;
    total: number;
    onToggleAll: () => void;
    onDelete: () => void;
    onClose: () => void
}) {
    const allSelected = total > 0 && count === total;
    return (
        <motion.div
            key="selection-bar"
            initial={{ height: 0, opacity: 0 }}
            animate={{ height: "auto", opacity: 1 }}
            exit={{ height: 0, opacity: 0 }}
            transition={{ duration: 0.2 }}
            className="z-20 shrink-0 overflow-hidden border-b bg-background"
        >
            <div className="flex h-12 items-center gap-3">
                <div className="flex flex-row justify-end items-center border border-amber-200">
                    <Button variant={"ghost"} onClick={onClose}>
                        <XIcon />
                    </Button>
                    <Checkbox
                        checked={allSelected}
                        indeterminate={!allSelected}
                        onCheckedChange={onToggleAll}
                    />
                </div>
                <span className="flex-1 font-medium">{count} selected</span>
                <div className="flex flex-row justify-end border border-amber-200">
                    <Button variant="ghost" size="icon" onClick={onDelete}>
                        <TrashIcon />
                    </Button>
                </div>
            </div>
        </motion.div>
    );
}
