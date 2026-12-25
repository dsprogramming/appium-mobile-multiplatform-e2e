# Handbook scripts

These files are copied from the [Mobile Team Handbook](https://github.com/dsprogramming/mobile-team-handbook).
Do not edit them here: propose the change in the handbook, and the next update brings it to every project.
The settings of this project are in `handbook.toml` in the root of the repository.

**ci**: the CI runs of a branch, why they failed, and the failed tests.

```bash
python3 scripts/handbook/ci/runs.py
python3 scripts/handbook/ci/runs.py --watch
python3 scripts/handbook/ci/runs.py --report
python3 scripts/handbook/ci/runs.py --list
python3 scripts/handbook/ci/runs.py --start
```

The short way: `scripts/handbook/hb` lists its commands, such as `scripts/handbook/hb ci --watch`.

How to take a newer version:

```bash
python3 scripts/handbook/handbook.py update
```

More: [connecting a project](https://github.com/dsprogramming/mobile-team-handbook/blob/main/docs/process/connect-a-project.md).

## License

Copyright (c) 2026 Oleksandr Abakumov.
The scripts are under the [PolyForm Noncommercial License 1.0.0](https://polyformproject.org/licenses/noncommercial/1.0.0), the other files under [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/legalcode).
They are free for noncommercial use, including volunteer projects; an organization's regular commercial work needs a permission.
All the terms: [LICENSE of the handbook 0.8.0](https://github.com/dsprogramming/mobile-team-handbook/blob/v0.8.0/LICENSE).
