Type: grilling
Status: ready-for-human
Blocked by: 03

# Where the key lives

## Question

How an API key is stored and found, given that it is never in `config.properties`: pick the credential store library (or none) from [OS credential store from Java](03-os-credential-store.md), the entry name per Provider, the environment variable fallback per Provider and which wins when both exist, what the Settings screen shows for a stored key (masked, replace, delete), what happens where no credential store exists, and how tests fake the store. `AnthropicChatModel` and `AnthropicModelCatalog` throw `IllegalArgumentException` at `build()` on a blank key, so a missing Anthropic key must be caught before the `ChatModel` is built ([Library and adapter shape](05-library-and-adapter-shape.md)). The research leaves two questions first: which operating systems must store a key in the first release (Windows only makes our own FFM adapter small), and whether a young single-maintainer library is acceptable for the code that holds the key. A native route also adds `--enable-native-access=ALL-UNNAMED` to the run profile, the surefire `argLine` and the packaged launcher.
