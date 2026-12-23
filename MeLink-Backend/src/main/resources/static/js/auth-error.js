function authError(error, text, fallback = text.invalid) {
    if (!error.status) return text.failed;
    if (text.locale !== 'vi') return error.message || text.failed;
    switch (error.status) {
        case 400: return fallback;
        case 401: return text.badLogin;
        case 403: return text.restricted;
        case 409: return text.duplicate;
        default: return text.failed;
    }
}
