import { useState, type ReactNode } from "react";
import { Dialog, DialogClose, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle, DialogTrigger } from "../ui/dialog";
import { Button } from "../ui/button";


type ConfirmDialogProps = {
    trigger: ReactNode,
    actionLabel: string,
    description: string,
    action: () => Promise<void>,
    disabled?: boolean
}


export default function ConfirmDialog({ trigger, actionLabel, description, action, disabled = false }: ConfirmDialogProps) {

    const [open, setOpen] = useState(false);
    const [loading, setLoading] = useState(false);


    const handleConfirm = async () => {
        setLoading(true);
        try {
            await action();
            setOpen(false);
        } catch (error) {
            console.error(error);
        } finally {
            setLoading(false);
        }
    }

    const triggerBtn: ReactNode = <Button variant={"destructive"} disabled={disabled}>{trigger}</Button>

    return (
        <Dialog open={open} onOpenChange={setOpen}>
            <DialogTrigger render={triggerBtn} />
            <DialogContent>
                <DialogHeader>
                    <DialogTitle>Are you absolutely sure?</DialogTitle>
                    <DialogDescription>
                        {description}
                    </DialogDescription>
                </DialogHeader>
                <DialogFooter>
                    <DialogClose render={<Button variant="outline" disabled={loading}>Cancel</Button>} />
                    <Button onClick={handleConfirm} variant="destructive" disabled={loading}>{actionLabel}</Button>
                </DialogFooter>
            </DialogContent>
        </Dialog>
    )
}