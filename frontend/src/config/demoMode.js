/**
 * Central demo-mode configuration flags.
 * Revert by setting VITE_HIDE_ML_TRAINING_STATUS=false (or removing .env.local).
 */
export const HIDE_ML_TRAINING_STATUS =
    import.meta.env.VITE_HIDE_ML_TRAINING_STATUS === 'true';

