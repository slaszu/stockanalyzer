#!/bin/bash

repo="https://github.com/slaszu/stockanalyzer/releases/download/TAG/stockanalyzer"

echo "Add tag name as argument"

repo=${repo/TAG/"$1"}

cmd="curl -L $repo -o ./stockanalyzer-github-release"

echo "Command: $cmd"
eval $cmd

chmod="chmod +x ./stockanalyzer-github-release"
echo "Command: $chmod"
eval $chmod