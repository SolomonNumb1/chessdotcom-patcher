# Play Coach compatibility

- Chess.com 280171 uses the already reviewed, hash-pinned DEX overlay.
- Other builds start from a vendor-signed XAPK. The patcher verifies the explanation engine fingerprint before offering the same text assets.
- The adaptive transform locates classes by role across the actual DEX layout, allocates a new DEX slot, checks the request fields and exact mandatory hook counts, and commits only after every check passes. This permits compatible changes in DEX ordering and the two observed request layouts (accessors and optimized fields).
- If a new build changes those contracts or the engine, it leaves coaches unchanged and explains that before installation. If no other patch can be applied, no replacement APK is built.
- Regression tests: XapkInputTest for extraction, signatures, duplicates and invalid archive paths; CoachForwardAcceptance for offline 280179 composition, coach hooks and artwork/text inventory, and signing the resulting base APK. Device QA is still needed for a new build: open the Play Coach picker, choose an official coach and check a greeting/feedback in Russian, then choose a local card and verify the profile greeting. Do not equate packaging tests with in-game completion.
