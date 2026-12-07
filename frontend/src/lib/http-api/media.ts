import type { ScrollParams, MediaAsset, Scroll, MediaAssetSummary } from "@/types";
import { api } from "../axios";

const url = "/media-assets";

export async function getStorageUsed() : Promise<number> {
	const {data:response} = await api.get(`/storage`)
	return response;
}

export async function uploadFile(file: File, parentId?:string): Promise<MediaAsset> {
	const formData = new FormData()
	formData.append("file", file)
	if(parentId) formData.append("parrentId", parentId)

	const {data: response} = await api.post(url, formData, {
		headers: { "Content-Type": "multipart/form-data" },
	})

	return response as MediaAsset;
}


export async function deleteMediaAsset(id: string, albumId?:string) : Promise<void> {
	await api.delete(`${url}/${id}`, {params: {albumId}});
}


export async function getCount() : Promise<number> {
	const {data: response} = await api.get(`${url}/count`)
	return response;
}



export async function getScroll(p: ScrollParams) : Promise<Scroll<MediaAssetSummary>> {
	const {data} = await api.get<Scroll<MediaAsset>>(url, {params: p});
	return data;

}

export async function getMediaAsset(id: string): Promise<MediaAsset> {
  const { data } = await api.get<MediaAsset>(`/media-assets/${id}`);
  return data;
}