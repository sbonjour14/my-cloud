import { AnimatePresence, motion } from "motion/react";
import { TrashIcon,} from "lucide-react";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";

export default function SelectionBar({ count, total, onToggleAll, onDelete }: {
    count: number;
    total: number;
    onToggleAll: () => void;
    onDelete: () => void;
}) {
    const allSelected = total > 0 && count === total;
    return (
        <AnimatePresence>
            {count > 0 && (
                <motion.div
                    key="selection-bar"
                    initial={{ height: 0, opacity: 0 }}
                    animate={{ height: "auto", opacity: 1 }}
                    exit={{ height: 0, opacity: 0 }}
                    transition={{ duration: 0.2 }}
                    className="z-20 shrink-0 overflow-hidden border-b bg-background"
                >
                    <div className="flex h-12 items-center gap-3 px-3">
                        <Checkbox
                            checked={allSelected}
                            indeterminate={!allSelected}
                            onCheckedChange={onToggleAll}
                        />
                        <span className="flex-1 font-medium">{count} selected</span>
                        <Button variant="ghost" size="icon" onClick={onDelete}>
                            <TrashIcon className="size-5" />
                        </Button>
                    </div>
                </motion.div>
            )}
        </AnimatePresence>
    );
}
