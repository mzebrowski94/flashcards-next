Type: grilling
Status: ready-for-human
Blocked by: 05

# Failures, timeouts and cancel

## Question

How the adapters fail, time out and stop, with the library chosen in [Library and adapter shape](05-library-and-adapter-shape.md):

- The mapping of each Provider's errors (server down, unknown Model, bad key, rate limit, overloaded, timeout, a reply cut by the length limit) into `ModelException` messages short enough for the AI panel's tooltip; whether those messages are localized.
- That no unchecked exception escapes the port (the ViewModel catches only `ModelException`; the handoff explains why). [Library and adapter shape](05-library-and-adapter-shape.md) settled that one class catches `RuntimeException` at the LangChain4j boundary, and lists the exceptions LangChain4j throws per status.
- `model.timeout` applied per call, and whether a retry is automatic for a 429 or 529 or left to the user's Retry. LangChain4j retries twice by default, also after I/O and parse errors, ignores `retry-after` and logs a WARN per retry; `maxRetries(0)` turns it off.
- Cancel: the switch to `Future.cancel(true)` in `AiPanelViewModel` and the change to Error Prone's `Interruption` check in `config/errorprone.cfg` (the human's edit), and how the library stops an HTTP request on interrupt and restores the flag. LangChain4j runs on the JDK client, which the library research saw stop in 3 ms on an interrupt over plain HTTP only; a throwaway spike checks HTTPS and a response already streaming before this is settled. [Provider APIs](02-provider-apis.md) lists which 429s and 529s are worth retrying.
