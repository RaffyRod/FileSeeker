import { formatSync } from "@scalar/kotlin-fmt";

const formatOptions = { style: "kotlinlang", maxWidth: 100 };

export const languages = [
    {
        name: "Kotlin",
        parsers: ["kotlin"],
        extensions: [".kt", ".kts"],
        vscodeLanguageIds: ["kotlin"],
    },
];

export const parsers = {
    kotlin: {
        astFormat: "kotlin",
        parse(text) {
            return { formatted: formatSync(text, formatOptions), text };
        },
        locStart() {
            return 0;
        },
        locEnd(node) {
            return node.text.length;
        },
    },
};

export const printers = {
    kotlin: {
        print(path) {
            return path.node.formatted;
        },
    },
};
