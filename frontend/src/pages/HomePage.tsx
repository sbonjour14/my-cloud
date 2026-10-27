import UploadButton from "@/components/buttons/uploadButton";
import { Gallery } from "@/components/gallery";
import Header from "@/components/header/header";
import type { AlbumCrumb } from "@/types";
import { useState } from "react";

export function HomePage() {
	// Parent
	const [path, setPath] = useState<AlbumCrumb[]>([]);

	// dérivé : plus de state séparé
	const currentAlbum = path.at(-1)?.id;

	// ouvrir un sous-album (on empile)
	const openAlbum = (album: AlbumCrumb) =>
		setPath((prev) => [...prev, album]);

	// cliquer sur un item du breadcrumb (on tronque jusqu'à lui)
	const goToIndex = (index: number) =>
		setPath((prev) => prev.slice(0, index + 1));

	// retour à la racine
	const goToRoot = () => setPath([]);

	return (
		<div className="flex h-screen w-full flex-col overflow-hidden">
			<Header />
			<main className="flex min-h-0 flex-1 flex-col">
				<Gallery
					currentAlbum={currentAlbum}
					path={path}
					onOpenAlbum={openAlbum}
					onNavigate={goToIndex}
					onRoot={goToRoot}
				/>
				{/* <AnimatePresence>
					{isSelectionMode && <SelectionBar
						count={selected.size}
						total={allIds.length}
						onToggleAll={toggleAll}
						onDelete={() => {
							selected.forEach((id) => deleteAsset(id));
							setSelected(new Set())
							setIsSelectonMode(false);
						}}
						onClose={onClose}
					/>}
				</AnimatePresence>
				<HomeGallery isSelectionMode={isSelectionMode} toggle={toggle} selectedItems={selected} /> */}
			</main>
		<UploadButton albumId={currentAlbum} className="fixed right-5 bottom-10" />
		</div>

	);
}