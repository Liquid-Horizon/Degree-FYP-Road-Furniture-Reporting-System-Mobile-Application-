package com.example.roadreportapplication.data.network
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

object SupabaseClient {
    val client = createSupabaseClient(
        supabaseUrl = "CONFIDENTIAL",
        supabaseKey = "CONFIDENTIAL"
    ) {
        install(Auth)
        install(Postgrest)
        install(Storage)
    }

}