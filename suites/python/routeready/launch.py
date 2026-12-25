from dataclasses import dataclass
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]


@dataclass(frozen=True)
class Launch:
    """How the app is opened.

    `flow` and `config` name files in `shared/fixtures`, which replace the bundled configuration as if the server had sent them.
    `large_text` tells whether the courier has set the text of the device to an accessibility size.
    """

    flow: str | None = None
    config: str | None = None
    large_text: bool = False

    @property
    def flow_json(self) -> str | None:
        return _fixture(self.flow)

    @property
    def config_json(self) -> str | None:
        return _fixture(self.config)


def _fixture(name: str | None) -> str | None:
    return None if name is None else (ROOT / "shared" / "fixtures" / f"{name}.json").read_text(encoding="utf-8")
