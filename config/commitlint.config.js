module.exports = {
    extends: ['@commitlint/config-conventional'],
    rules: {
        'type-empty': [2, 'never'],
        'type-enum': [
            2,
            'always',
            ['feat', 'fix', 'docs', 'style', 'refactor', 'perf', 'test', 'build', 'ci', 'chore', 'revert'],
        ],

        'scope-case': [2, 'always', 'lower-case'],
        'scope-enum': [
            2,
            'always',
            ['user', 'project', 'application', 'task', 'notification', 'common', 'api', 'db', 'security', 'config', 'deps'],
        ],

        'subject-empty': [2, 'never'],
        'subject-full-stop': [2, 'never', '.'],
        'subject-case': [2, 'always', 'lower-case'],
    },
};
