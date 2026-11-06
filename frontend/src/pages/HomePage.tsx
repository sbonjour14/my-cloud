import UploadButton from "@/components/buttons/uploadButton";
import { Gallery } from "@/components/gallery";
import Header from "@/components/header/header";
import { Spinner } from "@/components/ui/spinner";
import UploadPanel from "@/components/upload/upload-panel";
import { useUser } from "@/hooks/useUser";
import type { AlbumCrumb } from "@/types";
import { useState } from "react";

export function HomePage() {
	const { data: user, isLoading } = useUser();
	const [subPath, setSubPath] = useState<AlbumCrumb[]>([]);

	if (isLoading || !user) return <Spinner />;

	const rootAlbumId = user.rootAlbumId!;
	const currentAlbum = subPath.at(-1)?.id ?? rootAlbumId;

	const openAlbum = (album: AlbumCrumb) =>
		setSubPath((prev) => [...prev, album]);

	const goToIndex = (index: number) =>
		setSubPath((prev) => prev.slice(0, index + 1));

	const goToRoot = () => setSubPath([]);

	return (
		<div className="flex h-screen w-full flex-col overflow-hidden">
			<Header />
			<UploadPanel />
			<main className="flex min-h-0 flex-1 flex-col">
				<Gallery
					currentAlbum={currentAlbum}
					path={subPath}
					onOpenAlbum={openAlbum}
					onNavigate={goToIndex}
					onRoot={goToRoot}
				/>
			</main>
			<UploadButton albumId={currentAlbum} className="fixed right-5 bottom-10" />
		</div>
	);
}