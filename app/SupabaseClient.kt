import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.auth.Auth

val supabase = createSupabaseClient(
    supabaseUrl = "https://poztroqcyobwmvfeqtqc.supabase.co",
    supabaseKey = "poztroqcyobwmvfeqtqc"
) {
    install(Postgrest)
    install(Auth)
}

