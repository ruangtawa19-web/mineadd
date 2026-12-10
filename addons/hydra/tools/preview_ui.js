// Pengganti @minecraft/server-ui untuk preview (menu tidak ditampilkan).
export class ActionFormData { title() { return this; } body() { return this; } button() { return this; } show() { return Promise.resolve({ canceled: true }); } }
