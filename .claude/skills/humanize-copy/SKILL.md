---
name: humanize-copy
description: Two-pass writing audit and rewrite for Vietnamese and English copy (UI strings, README, docs, website, and AI prompts), modeled on blader/humanizer and Wikipedia's Signs of AI Writing while enforcing docs/spec/copy.md.
---
1. **Pass 1 — Read whole draft & spot AI tells:**
   - Remove stiff transitions ("hơn nữa", "ngoài ra", "không chỉ... mà còn...", "moreover", "furthermore", "delve", "it's worth noting").
   - Cut hollow hype ("mạnh mẽ", "liền mạch", "đột phá", "tối ưu hóa trải nghiệm", "seamless", "elevate", "unleash", "next-gen", "robust", "cutting-edge").
   - Break artificial rule-of-three padding, excessive em dashes, and tidy wrap-up summary clichés.
2. **Respect `docs/spec/copy.md`:** Never introduce banned UI words checked by `InterfaceTextTest` ("Liquid Glass", "kính lỏng", "siêu", "cực", "tuyệt đối", "thông minh", "chuyên sâu", "Pro", "hệ sinh thái", "1 chạm", "trải nghiệm", "tối ưu", ` & `, `•`, `·`, `✨`).
3. **Pass 2 — Concrete voice & fact check:**
   - Mix short and medium sentences. State concrete behavior ("tách khóa AI khỏi sao lưu Google") instead of abstract praise.
   - Verify every number, version, file path, command, and quote matches the original codebase exactly without invention or drift.
