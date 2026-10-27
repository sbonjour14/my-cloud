export type RegisterFormBody = {
  displayName: string,
  email: string,
  password: string,
}

export type LoginFormBody = {
  email : string,
  password : string
}

export type FileType = "IMAGE" | "VIDEO"

export type Role = "USER" | "ADMIN";

export type RegisterResponse = {
  id : string,
  email : string,
  displayName : string,
  createdAt : string,
  role : Role,
}

export type UserResponse = {
  id: string,
  email: string,
  displayName: string,
  role: Role,
  createdAt: string,
  rootAlbumId: string
}

export type MediaAssetDetailResponse = {
  id: string,
  filename: string,
  url: string
  thumbnailUrl: string,
  createdAt: string,
  takenAt: string,
  hasThumbnail: boolean,
  type: FileType
}

export type MediaAssetSummaryResponse = {
  id: string,
  takenAt: string,
  hasThumbnail: boolean,
  type: FileType
}

export type ByteRange = {
  byteStart: number,
  byteEnd: number
}

export type UploadSessionStatus =  "UPLOADING" | "PAUSED" | "COMPLETE"

export type UploadSessionResponse = {
  status: UploadSessionStatus,
  totalSize: number,
  uploadedSize: number,
  uploadedRanges: ByteRange[]
}


export type ScrollParams = {
  cursor?:string, 
  order: "ASC" | "DESC",
  size?:number, 
  type?: FileType,
  albumId?: string
}

export type Scroll<T> = {items: T[], nextCursor: string | null}

// types.ts
export type AlbumCrumb = { id: string; label: string };