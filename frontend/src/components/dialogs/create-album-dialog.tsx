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
import { Spinner } from "../ui/spinner"
import { useCreateAlbum } from "@/hooks/album/useCreateAlbum"
import axios from "axios"



export function CreateAlbumDialog({open, onOpenChange, onCreate, albumId, className} : {open: boolean, onOpenChange:(open:boolean) => void, onCreate:() => void, albumId?:string ,className?: string}) {
    const {register, handleSubmit, setError, reset ,clearErrors, formState: {errors}} = useForm({
        defaultValues: {"name": "Untitled-Album"}
    });
    
    const {mutateAsync: createAlbum, isPending:loading} = useCreateAlbum();
    
    const openChange = (o:boolean) => {
        if(!o)
            reset();
        onOpenChange(o);
    }

    const onSubmit = async (data: {name?:string}) => {
        if(!data.name || data.name === "") {
            setError("name", {message: "Can not be empty"});
        }
        try {
            await createAlbum({ name: data.name!, parentId: albumId })
            onCreate();
            openChange(false);
        } catch (error){
            if (axios.isAxiosError(error)) {
                const status = error.response?.status;
                const msg = error.response?.data?.message;

                if (status === 409) {
                    setError("name", {message: "An album with this name already exists"});
                } else {
                    setError("name", {message: msg?? "An error occured while creating the album"});
                }
            } else {
                setError("name", {message: "Unexpected Error"});
            }
        }
        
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
                            <Button type="submit" disabled={loading}>
                                {loading && <Spinner />}
                                Create
                            </Button>
                        </div>
                    </form>
                </div>
            </DialogContent>
        </Dialog>
    )
}