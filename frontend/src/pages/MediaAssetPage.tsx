import { useNavigate, useParams } from "react-router";
import { useMediaAsset } from "@/hooks/mediaAsset/useMediaAsset";
import { Spinner } from "@/components/ui/spinner";
import { Button } from "@/components/ui/button";
import { ArrowLeftIcon, DownloadIcon } from "lucide-react";
import { fileUrl } from "@/lib/axios";

export default function MediaAssetPage() {
    const { id } = useParams<{ id: string }>();
    const navigate = useNavigate();
    const { data: ma, status, error } = useMediaAsset(id!);

    if (status === "pending")
        return <div className="w-full h-screen flex justify-center items-center"><Spinner /></div>;
    if (status === "error")
        return <p>{error.message}</p>;

    return (
        <div className="flex flex-col h-screen">
            <div className="flex items-center justify-between p-2">
                <Button variant="ghost" size="icon"onClick={() => navigate("/")} >
                    <ArrowLeftIcon />
                </Button>
                <span className="truncate text-sm font-medium">{ma.filename}</span>
                <Button
                    variant="ghost"
                    size="icon"
                    nativeButton={false}
                    render={<a href={fileUrl(ma.url)} download={ma.filename} />}
                >
                    <DownloadIcon />
                </Button>
            </div>
            <div className="flex flex-1 min-h-0 items-center justify-center bg-black">
                {ma.type === "VIDEO"
                    ? <video src={fileUrl(ma.url)} controls className="max-h-full max-w-full" />
                    : <img src={fileUrl(ma.url)} alt={ma.filename} className="max-h-full max-w-full object-contain" />}
            </div>
        </div>
    );
}