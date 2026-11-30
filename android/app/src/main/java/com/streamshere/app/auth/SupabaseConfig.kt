package com.streamshere.app.auth

/**
 * Projet Supabase de StreamShere. La clé publiée ici est une **clé publique** : elle est faite
 * pour vivre dans l'application, où elle est de toute façon lisible. Ce qui protège les données,
 * ce sont les règles RLS du projet, pas le secret de cette clé.
 *
 * Ne jamais placer ici une clé `sb_secret_…` ni l'ancienne `service_role` : elles contournent
 * les règles RLS et donneraient à quiconque décompile l'APK un accès total à la base.
 */
object SupabaseConfig {
    const val PROJECT_URL = "https://wdaauxpzkhpozkonovbs.supabase.co"
    const val PUBLISHABLE_KEY = "sb_publishable_MUaCFISCjQsLI5VsH5aGHg_OgeVPlYw"
    const val AUTH_BASE = "$PROJECT_URL/auth/v1"
}
