import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog"
import { Field, FieldError } from "../ui/field"
import { Input } from "../ui/input"
import { Button } from "../ui/button"
import { useForm } from "react-hook-form"



export function CreateAlbumDialog({open, onOpenChange ,className} : {open: boolean, onOpenChange:(open:boolean) => void,className?: string}) {

    const {register, handleSubmit, setError, reset ,clearErrors, formState: {errors}} = useForm({
        defaultValues: {"name": "Untitled-Album"}
    });
    
    const onSubmit = (data: {name?:string}) => {
        if(!data.name || data.name === "") {
            setError("name", {message: "Can not be empty"});
        }
        console.log(data.name);
        
    }
    const openChange = (o:boolean) => {
        if(!o)
            reset();
        onOpenChange(o);
    }

    return (
        <Dialog open={open} onOpenChange={openChange}>
            <DialogContent className={className}>
                <DialogHeader>
                    <DialogTitle>Create Album</DialogTitle>
                </DialogHeader>
                <div>
                    <form className="flex flex-col gap-3" onSubmit={handleSubmit(onSubmit)}>
                        <Field>
                            <Input
                                type="text"
                                defaultValue={"Untitled-Album"}
                                onFocus={(e) => e.target.select()}
                                {...register("name", {
                                    onChange: () => clearErrors("name")
                                })}
                            >
                            </Input>
                            {!!errors.name && <FieldError className="h-10">{errors.name?.message as string}</FieldError>}
                        </Field>
                        <div className="flex justify-end gap-5">
                            <Button
                                type="button"
                                onClick={() => openChange(false)}
                            >
                                Cancel
                            </Button>
                            <Button
                                type="submit"
                            >
                                Create
                            </Button>
                        </div>
                    </form>
                </div>
            </DialogContent>
        </Dialog>
    )
}