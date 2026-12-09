// Bedrock menyediakan console global, tapi lib es2022 tidak mendefinisikannya.
declare const console: { log(...args: unknown[]): void; warn(...args: unknown[]): void; error(...args: unknown[]): void };
