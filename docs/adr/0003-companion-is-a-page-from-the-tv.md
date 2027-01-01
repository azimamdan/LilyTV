# The companion is a page from the TV, without encryption

The phone companion of version 1.1 is a web page that LilyTV serves in the home network over HTTP, with pairing through a QR code. It is made for iPhone and Android and needs no server, no account, no cost and no internet. The price is that the connection is not encrypted and the page is not a full PWA. The owner accepts both limits.

## Considered options

- **Hosted PWA that calls the TV over HTTP.** Not selected: browsers block calls from an HTTPS page to an HTTP address. Chrome makes an exception after a question, but we found no sign that Safari does.
- **Hosted PWA with a relay server.** Not selected: it needs a server that somebody must keep, and it fails without internet.
- **Hosted PWA with WebTransport and a certificate hash.** Encrypted and direct, but new and not tested. It is the first candidate if encryption becomes necessary, so the commands do not depend on HTTP.

## Consequences

- A person in the same network with the right tools can read or change the traffic, and can copy the access of a paired phone. Thus, the page never asks for a password, never shows "Continue watching" titles, and cannot uninstall, reset or pair.
- The page does not open when the TV is in standby. The browser then shows its own error.
- A new TV address is a new site for the browser, so each phone must pair again. A fixed address in the router prevents this.
- The server must check each request itself (pairing, `Host`, `Origin`), because LilyTV cannot rely on the browser to protect a local page from other websites.
