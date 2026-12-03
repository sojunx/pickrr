# Parking lot

Ideas and problems noticed mid-task. Write them down and get back to the current task.
Pick them up when planning the next slice.

- [ ] `UserService.findAll`: clients can sort by `passwordHashed` (`?sort=passwordHashed`). Block it. A good first TDD exercise.
- [ ] `V2__seed.sql`: in `user_roles`, `AND NOT EXISTS` only applies to the last `OR` branch (operator precedence). Add parentheses or use `ON CONFLICT DO NOTHING`.
- [ ] `V1__init.sql`: `user_roles.user_id` / `role_id` are `BIGSERIAL`. Foreign keys should be `BIGINT` (BIGSERIAL creates pointless sequences).
- [ ] Decide whether the `buyer`/`seller` roles are still needed now that selling = owning a store.
