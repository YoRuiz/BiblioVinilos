package com.bibliovinilo.domain

/** Resultado de "Añadir a mi biblioteca" (RF-05). */
sealed interface AddToLibraryResult {
    /** Se ha añadido una edición que no estaba en ninguna lista. */
    data object Added : AddToLibraryResult

    /** Estaba en la Wishlist: se ha ejecutado RF-09. */
    data object MovedFromWishlist : AddToLibraryResult

    /** Ya estaba en la Biblioteca: no se hace nada (R-01). */
    data object AlreadyInLibrary : AddToLibraryResult
}

/** Resultado de "Añadir a la wishlist" (RF-06). */
sealed interface AddToWishlistResult {
    data object Added : AddToWishlistResult

    /** "Ya lo tienes": está en la Biblioteca y no se añade (R-03). */
    data object AlreadyOwned : AddToWishlistResult

    /** Ya estaba en la Wishlist (R-01). */
    data object AlreadyInWishlist : AddToWishlistResult
}
