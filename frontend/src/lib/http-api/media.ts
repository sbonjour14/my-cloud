import type { ScrollParams, MediaAssetDetailResponse, Scroll, MediaAssetSummaryResponse } from "@/types";
import { api } from "../axios";

const url = "/media-assets";

export async function getStorageUsed() : Promise<number> {
	const {data:response} = await api.get(`/storage`)
	return response;
}

export async function uploadFile(file: File, parentId?:string): Promise<MediaAssetDetailResponse> {
	const formData = new FormData()
	formData.append("file", file)
	if(parentId) formData.append("parrentId", parentId)

	const {data: response} = await api.post(url, formData, {
		headers: { "Content-Type": "multipart/form-data" },
	})

	return response as MediaAssetDetailResponse;
}


export async function deleteMediaAsset(id: string, albumId?:string) : Promise<void> {
	await api.delete(`${url}/${id}`, {params: {albumId}});
}


export async function getCount() : Promise<number> {
	const {data: response} = await api.get(`${url}/count`)
	return response;
}



export async function getScroll(p: ScrollParams) : Promise<Scroll<MediaAssetSummaryResponse>> {
	const {data} = await api.get<Scroll<MediaAssetDetailResponse>>(url, {params: p});
	return data;

}