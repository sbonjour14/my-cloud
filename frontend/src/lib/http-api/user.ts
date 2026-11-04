import type { User } from "@/types";
import { api } from "../axios";



export async function me() : Promise<User> {
    const {data:response} =    await api.get("/me");
    return response;
}