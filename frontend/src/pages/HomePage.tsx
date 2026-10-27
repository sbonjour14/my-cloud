import UploadButton from "@/components/buttons/uploadButton";
import Header from "@/components/header/header";
import HomeGallery from "@/components/media-asset/HomeGallery";
import SelectionBar from "@/components/selection-bar";
import { useDeleteMediaAsset } from "@/hooks/mediaAsset";
import { useInfiniteMediaAssets } from "@/hooks/mediaAsset/useInfiniteMediaAssets";
import type { ScrollParams } from "@/types";
import { AnimatePresence } from "motion/react";
import { useEffect, useState } from "react";

const params: ScrollParams = {
	order: "ASC",
	size: 30,
};
export function HomePage() {
	const [selected, setSelected] = useState<Set<string>>(new Set());
	const [isSelectionMode, setIsSelectonMode] = useState<boolean>(false);
	const toggle = (id: string) => setSelected((prev) => {
		const next = new Set(prev);
		if (next.has(id)) next.delete(id);
		else next.add(id);
		return next;
	});
	const { data } = useInfiniteMediaAssets(params);
	const allIds = data?.pages.flatMap((p) => p.items.map((i) => i.id)) ?? [];

	const toggleAll = () =>
		setSelected(selected.size === allIds.length ? new Set() : new Set(allIds));

	const unselectAll = () => setSelected(new Set())

	const { deleteAsset } = useDeleteMediaAsset();


	useEffect(() => {
		if (selected.size > 0)
			setIsSelectonMode(true);

	}, [selected])

	const onClose = () => {
		unselectAll();
		setIsSelectonMode(false);
	}

	return (
		<div className="flex h-screen w-full flex-col overflow-hidden">
			<Header />
			<main className="flex min-h-0 flex-1 flex-col">
				<AnimatePresence>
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
				<HomeGallery isSelectionMode={isSelectionMode} toggle={toggle} selectedItems={selected} />
			</main>
		<UploadButton className="fixed right-5 bottom-10" />
		</div>

	);
}