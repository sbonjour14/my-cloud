export const createUrl = "/albums"


export interface AlbumSummary {
  createdAt: string,
  id: string,
  parentId: string,
  name: string
}

export interface Album extends AlbumSummary {
  description: string;
}


export type CreateAlbumRequest = {
    name: string
    parentId?: string
}
