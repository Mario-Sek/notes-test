import assert from 'node:assert/strict';
import test from 'node:test';
import axios from 'axios';
import { createServer } from 'vite';

test('search sends an encoded keyword to the notes API', async () => {
    const vite = await createServer({
        server: { middlewareMode: true, hmr: false, watch: null },
    });
    const originalAdapter = axios.defaults.adapter;
    try {
        const notes = [{ id: 1, title: 'Study & review' }];
        // Capture the request at the transport boundary without a browser or backend.
        axios.defaults.adapter = async (config) => {
            assert.equal(config.method, 'get');
            assert.equal(config.url, '/notes/search?keyword=Study%20%26%20review');
            return { data: notes };
        };
        const { noteService } = await vite.ssrLoadModule('/src/services/noteService.js');
        assert.deepEqual(await noteService.searchNotes('Study & review'), notes);
    } finally {
        axios.defaults.adapter = originalAdapter;
        await vite.close();
    }
});
