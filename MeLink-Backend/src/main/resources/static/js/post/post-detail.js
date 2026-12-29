// 게시글 상세 화면: 글 + 좋아요 + 댓글·대댓글 + 쪽지 보내기 + 신고
document.addEventListener('DOMContentLoaded', () => {
    const postId = document.getElementById('postDetail').dataset.postId;
    const likeButton = document.getElementById('likeButton');
    const likeCount = document.getElementById('likeCount');
    const commentList = document.getElementById('commentList');
    const commentEmpty = document.getElementById('commentEmpty');
    const commentForm = document.getElementById('commentForm');
    const commentInput = document.getElementById('commentInput');

    let liked = false;
    let schoolId = null;   // 쪽지 보낼 때 같은 학교인지 확인용

    // ===== 글 =====
    async function loadPost() {
        try {
            const post = await MelinkApi.get('/api/posts/' + postId);
            document.getElementById('schoolName').textContent = post.schoolName;
            document.getElementById('postTitle').textContent = post.title;
            document.getElementById('postMeta').textContent =
                post.authorNickname + ' · ' + MelinkApi.formatDate(post.createdAt)
                + (post.updatedAt && post.updatedAt !== post.createdAt ? ' (수정됨)' : '');
            document.getElementById('postContent').textContent = post.content;
            document.getElementById('backLink').href = '/posts?schoolId=' + post.schoolId;

            schoolId = post.schoolId;
            liked = post.liked;
            showLike(post.likeCount);

            if (post.mine) {
                document.getElementById('ownerMenu').classList.remove('hidden');
                document.getElementById('editLink').href = '/posts/' + postId + '/edit';
            } else {
                const messageButton = document.getElementById('messageButton');
                messageButton.classList.remove('hidden');
                messageButton.addEventListener('click', () => openMessage(post.authorId, post.authorNickname));

                const reportButton = document.getElementById('reportButton');
                reportButton.classList.remove('hidden');
                reportButton.addEventListener('click', () => ReportDialog.open('POST', post.postId));
            }
        } catch (e) {
            alert(e.status === 401 ? '로그인이 필요해요.' : e.message);
        }
    }

    // 글·댓글 작성자에게 쪽지 보내기 창 열기 (message-compose.js)
    function openMessage(receiverId, receiverName) {
        MessageCompose.open({ receiverId: receiverId, receiverName: receiverName, schoolId: schoolId });
    }

    document.getElementById('deleteButton').addEventListener('click', async () => {
        if (!confirm('글을 삭제할까요?')) return;
        try {
            await MelinkApi.remove('/api/posts/' + postId);
            location.href = document.getElementById('backLink').href;
        } catch (e) {
            alert(e.message);
        }
    });

    // ===== 좋아요 =====
    function showLike(count) {
        likeCount.textContent = count;
        likeButton.classList.toggle('is-liked', liked);
    }

    likeButton.addEventListener('click', async () => {
        likeButton.disabled = true;
        try {
            const url = '/api/posts/' + postId + '/likes';
            // 응답 { liked, likeCount }로 버튼과 숫자를 바로 바꾼다
            const result = liked ? await MelinkApi.remove(url) : await MelinkApi.post(url);
            liked = result.liked;
            showLike(result.likeCount);
        } catch (e) {
            alert(e.message);
        } finally {
            likeButton.disabled = false;
        }
    });

    // ===== 댓글 =====
    async function loadComments() {
        try {
            const comments = await MelinkApi.get('/api/posts/' + postId + '/comments');
            commentList.innerHTML = '';
            let total = 0;
            comments.forEach(comment => {
                commentList.appendChild(makeComment(comment, false));
                total += 1 + comment.replies.length;
            });
            document.getElementById('commentCount').textContent = total;
            commentEmpty.classList.toggle('hidden', comments.length > 0);
        } catch (e) {
            alert(e.message);
        }
    }

    // 댓글 한 개 (isReply가 true면 대댓글). 삭제된 댓글은 서버가 아예 안 보내 준다.
    function makeComment(comment, isReply) {
        const li = MelinkApi.el('li', isReply ? 'comment reply' : 'comment');

        const head = MelinkApi.el('div', 'comment-head');
        head.appendChild(MelinkApi.el('strong', '', comment.authorNickname));
        head.appendChild(MelinkApi.el('span', 'card-meta', MelinkApi.formatDate(comment.createdAt)));
        li.appendChild(head);

        const body = MelinkApi.el('p', 'comment-body', comment.content);
        li.appendChild(body);

        const actions = MelinkApi.el('div', 'comment-actions');
        // 답글은 원댓글에만 (대댓글의 답글도 원댓글 아래로 달린다)
        if (!isReply) {
            const replyButton = MelinkApi.el('button', 'text-button', '답글');
            replyButton.type = 'button';
            replyButton.addEventListener('click', () => toggleReplyForm(li, comment.commentId));
            actions.appendChild(replyButton);
        }
        if (comment.mine) {
            const editButton = MelinkApi.el('button', 'text-button', '수정');
            editButton.type = 'button';
            editButton.addEventListener('click', () => openEditForm(comment, body, actions));
            actions.appendChild(editButton);

            const deleteButton = MelinkApi.el('button', 'text-button', '삭제');
            deleteButton.type = 'button';
            deleteButton.addEventListener('click', () => deleteComment(comment.commentId, isReply));
            actions.appendChild(deleteButton);
        } else {
            const messageButton = MelinkApi.el('button', 'text-button', '쪽지');
            messageButton.type = 'button';
            messageButton.addEventListener('click', () => openMessage(comment.authorId, comment.authorNickname));
            actions.appendChild(messageButton);

            const reportButton = MelinkApi.el('button', 'text-button', '신고');
            reportButton.type = 'button';
            reportButton.addEventListener('click', () => ReportDialog.open('COMMENT', comment.commentId));
            actions.appendChild(reportButton);
        }
        li.appendChild(actions);

        // 대댓글 목록
        if (!isReply && comment.replies && comment.replies.length > 0) {
            const replyList = MelinkApi.el('ul', 'reply-list');
            comment.replies.forEach(reply => replyList.appendChild(makeComment(reply, true)));
            li.appendChild(replyList);
        }
        return li;
    }

    // 답글 입력칸 열기/닫기
    function toggleReplyForm(li, parentCommentId) {
        const opened = li.querySelector(':scope > .reply-form');
        if (opened) {
            opened.remove();
            return;
        }
        const form = MelinkApi.el('form', 'comment-form reply-form');
        const textarea = MelinkApi.el('textarea');
        textarea.rows = 2;
        textarea.maxLength = 1000;
        textarea.placeholder = '답글을 남겨 보세요';
        const button = MelinkApi.el('button', 'btn btn-primary btn-small', '등록');
        button.type = 'submit';
        form.appendChild(textarea);
        form.appendChild(button);

        form.addEventListener('submit', async (event) => {
            event.preventDefault();
            await createComment(textarea.value, parentCommentId);
        });

        const actions = li.querySelector(':scope > .comment-actions');
        actions.after(form);
        textarea.focus();
    }

    async function createComment(text, parentCommentId) {
        const content = text.trim();
        if (!content) {
            alert('내용을 입력해 주세요.');
            return false;
        }
        try {
            await MelinkApi.post('/api/posts/' + postId + '/comments', {
                content: content,
                parentCommentId: parentCommentId
            });
            await loadComments();
            return true;
        } catch (e) {
            alert(e.message);
            return false;
        }
    }

    // 댓글 자리에서 바로 수정: 글자 → 입력칸 + 저장/취소 버튼
    function openEditForm(comment, body, actions) {
        const form = MelinkApi.el('form', 'comment-form edit-form');
        const textarea = MelinkApi.el('textarea');
        textarea.rows = 3;
        textarea.maxLength = 1000;
        textarea.value = comment.content;

        const buttons = MelinkApi.el('div', 'edit-buttons');
        const cancelButton = MelinkApi.el('button', 'btn btn-small', '취소');
        cancelButton.type = 'button';
        const saveButton = MelinkApi.el('button', 'btn btn-primary btn-small', '저장');
        saveButton.type = 'submit';
        buttons.appendChild(cancelButton);
        buttons.appendChild(saveButton);

        form.appendChild(textarea);
        form.appendChild(buttons);

        // 원래 글자와 버튼은 잠깐 숨긴다
        body.classList.add('hidden');
        actions.classList.add('hidden');
        body.after(form);
        textarea.focus();

        cancelButton.addEventListener('click', () => {
            form.remove();
            body.classList.remove('hidden');
            actions.classList.remove('hidden');
        });

        form.addEventListener('submit', async (event) => {
            event.preventDefault();
            const content = textarea.value.trim();
            if (!content) {
                alert('내용을 입력해 주세요.');
                return;
            }
            saveButton.disabled = true;
            try {
                await MelinkApi.patch('/api/comments/' + comment.commentId, { content: content });
                loadComments();
            } catch (e) {
                alert(e.message);
                saveButton.disabled = false;
            }
        });
    }

    async function deleteComment(commentId, isReply) {
        const message = isReply ? '답글을 삭제할까요?' : '댓글을 삭제할까요? 달린 답글도 함께 삭제돼요.';
        if (!confirm(message)) return;
        try {
            await MelinkApi.remove('/api/comments/' + commentId);
            loadComments();
        } catch (e) {
            alert(e.message);
        }
    }

    commentForm.addEventListener('submit', async (event) => {
        event.preventDefault();
        const ok = await createComment(commentInput.value, null);
        if (ok) commentInput.value = '';
    });

    // 댓글의 쪽지 버튼이 학교 ID를 쓰므로 글을 먼저 불러온다
    loadPost().then(loadComments);
});
