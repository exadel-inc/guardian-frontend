const { execa } = require('execa');

const getCurrentBranchName = () =>
	execa('git', ['symbolic-ref', '--short', 'HEAD']).then(
		({ stdout }) => stdout,
	);

const hasRemoteBranch = (branch) =>
	execa('git', ['status', '--porcelain', '-b']).then(({ stdout }) =>
		stdout.includes(`...origin/${branch}`),
	);

// return files that have changed locally
// compared to remote feature branch
const diffAgainstRemote = (branch) =>
	execa('git', [
		'diff',
		'--name-only',
		'HEAD',
		`origin/${branch}`,
		'^origin/main', // excluding changes already in origin/main
	]).then(({ stdout }) => stdout.split('\n'));

// return files that have changed
// compared to local main branch
const diffAgainstMain = () =>
	execa('git', ['diff', '--name-only', 'HEAD', 'origin/main']).then(
		({ stdout }) => stdout.split('\n'),
	);

const getChangedFiles = () =>
	getCurrentBranchName().then((localBranch) =>
		hasRemoteBranch(localBranch).then((remoteBranchExists) => {
			if (remoteBranchExists) {
				return diffAgainstRemote(localBranch);
			}

			return diffAgainstMain();
		}),
	);

module.exports = getChangedFiles;
