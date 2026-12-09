import { useUser } from "@/hooks/useUser";
import AvatarAction from "../avatar-action";
import NavDrawer from "./navdrawer";
import { useSelect } from "@/stores/SelectionStore";
import SelectionBar from "../selection-bar";
import { AnimatePresence, motion } from "motion/react";

export default function Header({currentAlbum}: {currentAlbum?:string}) {
    const { data: user, isLoading } = useUser();
    const isSelectionMode = useSelect(s => s.isSelectionMode);

    if (isLoading || !user) return null;

    return (
        <div className="sticky top-0 z-20 h-16 w-full border-b border-border bg-background sm:h-20">
            <AnimatePresence mode="wait" initial={false}>
                {isSelectionMode ? (
                    <SelectionBar key="selection-bar" currentAlbum={currentAlbum}/>
                ) : (
                    <motion.div
                        key="default-header"
                        initial={{ opacity: 0 }}
                        animate={{ opacity: 1 }}
                        exit={{ opacity: 0 }}
                        transition={{ duration: 0.2 }}
                        className="flex h-full w-full flex-row items-center justify-between px-4"
                    >
                        <NavDrawer className="h-screen" user={user} />
                        <p>HOME</p>
                        <AvatarAction user={user} />
                    </motion.div>
                )}
            </AnimatePresence>
        </div>
    );
}