# Gallery feedback

This Cloudflare Worker and its D1 database power the shared review on the hosted gallery. The travel companion API is independent. A regular visit to the public site makes no feedback requests.

A review is a link for a small group. The URL fragment contains 24 random bytes encoded as base64url. Its SHA-256 digest identifies an allowed room. The client sends the key in an Authorization header only to the feedback endpoint. The app uses a random browser-local writer ID to enable deletion of your own notes. Display names do not verify identity. Each comment stores a name, text, time, view reference and a digest identifying the writer within that room. Anyone with the link can read the notes. Do not enter booking references or personal travel details.

The operator controls access by adding or removing entries in the rooms table. To close a room, remove its comments and then its room row. The site has no public room creation endpoint. Keep invitation URLs out of issues and the repository. The public view button removes the fragment before copying.

## Deployment

- Use `npm ci` in this directory and the project-local Cloudflare CLI.
- Create a dedicated D1 database named `viaggio-review`. Apply [schema.sql](schema.sql) to the database using `cf d1 query`. Insert the lowercase hex digest of the invitation key as the room ID.
- Set the expected web origin in [src/index.ts](src/index.ts) and the API URL in [feedback.js](../docs/feedback.js) for your deployment.
- Run `npm run typecheck` and `npm run deploy`. Verify with two independent browser profiles. The gallery expects the invitation in the `review` fragment parameter.
