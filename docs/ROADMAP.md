# Roadmap

What comes next for this suite, in this order.
A finished item leaves the list.

## 1. Prove CI in every language

- [ ] Java passes on Android and iOS on GitHub.
- [ ] Kotlin, Python, Ruby, TypeScript and C# pass there too, each started with `./e2e ci`.
- [ ] The weekly run of every language passes twice in a row.

## 2. Move the choice of language into the Mobile Team Handbook

`./e2e` is tried here first, because this is the project with the most to choose from.
Its useful part is general: it reads the `choice` inputs of a workflow and offers them as lists, so it fits any project.

- [ ] `./e2e ci` has been used for every language, and what was awkward is fixed here.
- [ ] `hb ci --start` in the [handbook](https://github.com/dsprogramming/mobile-team-handbook) offers the `choice` inputs of the workflow itself, with a self-test and both languages of its guide.
- [ ] This project takes that release with `scripts/handbook/hb update`, and `./e2e` keeps only what is specific to it: the runs on this computer.
